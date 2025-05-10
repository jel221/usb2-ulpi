package utm

import chisel3._
import chisel3.util._
import chisel3.util.{switch, is}


object UlpiPHY {
    object State extends ChiselEnum {
        val Idle, RxCmd, TxCmd, Turnaround, RxData, TxData, RegGet, RegPut, LowPower = Value
        // 1. Idle: Dir is low and there is no data
        // 2. RxCmd: The PHY transmits data to the LINK.
        // 3. TxCmd: The LINK transmits data to the PHY.
        // 4. Turnaround: Self-explanatory.
        // 5. RxData: The PHY transmits data to the LINK.
        // 6. TxData: The LINK transmits data to the PHY.
        // 7. RegGet: The LINK reads a value from the PHY's register map.
        // 8. RegPut: The LINK writes a value to the PHY's register map.
        // 9. LowPower: Low Power Mode.
    }

    object CmdCode extends ChiselEnum {
        val Special   = Value(0x0.U)
        val Transmit  = Value(0x1.U)
        val RegWrite  = Value(0x2.U)
        val RegRead   = Value(0x3.U)
    }
}


class UlpiPHY(dataWidth: Int)
    extends Module {

  import UlpiPHY.State
  import UlpiPHY.State._
  import UlpiPHY.CmdCode
  import UlpiPHY.CmdCode._


  val io = IO(new Bundle {
    val clk = Output(Clock()) // This is the interface clock.
    
    val dir = Output(Bool())
    val stp = Input(Bool())
    val nxt = Output(Bool())

    /* Need a blackbox to have Verilog's inout for the bidirectional bus.
       You can have Analog types in Chisel, but you can only connect them with other Analog types. */
    val oe = Output(Bool())
    val data_out = Output(UInt(dataWidth.W))
    val data_in = Input(UInt(dataWidth.W))

    //val in_clk = Input(Clock()) // 60 MHz
    val rst = Input(Bool())
    val utm_rst = Output(Reset()) // This resets everything but the interface/registers.
    
    /* This deliberately is not a Decoupled to match the interface for RX. */
    val tx_valid = Output(Bool())
    val tx_ready = Input(Bool())
    val tx_data = Output(UInt(dataWidth.W))
    val tx_eop = Output(Bool())
    val op_mode = Output(UInt(2.W))
    
    /* No ready/valid interface for RX because
       1. The LINK should always be ready to receive data
       2. The specifications simply don't have a RX_READY for the reason above. */
    val rx_valid = Input(Bool())
    val rx_data = Input(UInt(dataWidth.W))
    val rx_active = Input(Bool())
    val rx_error = Input(Bool())
    val rx_linestate = Input(UInt(2.W))

    val host_disconnect = Input(Bool())
    val vbus_valid      = Input(Bool())  
    val sess_end        = Input(Bool())
    val a_valid         = Input(Bool()) // Equivalent to UTMI SessValid.
    val ld_dig          = Input(Bool()) // Equivalent to UTMI ldGnd.

    val suspend_m = Output(Bool()) 

    val DEBUG = Output(State()) // Monitoring the state for simulation/debugging purposes.
  })

  /* Register map instantiation and interface definition. */
  val regmap = Module(new UlpiRegmap(vendorID=0xDEAD, productID=0xBEEF)) // vendor/device-specific
  val regmap_addr = WireInit(0.U(8.W))
  val regmap_dataIn = WireInit(0.U(8.W))
  val regmap_en_r = WireInit(false.B)
  val regmap_en_w = WireInit(false.B)
  val regmap_rst_suspend = WireInit(false.B)
  regmap.io.clk  := clock // FIXME: If you clockgate the regmap
  regmap.io.addr := regmap_addr
  regmap.io.dataIn := regmap_dataIn
  regmap.io.en_r := regmap_en_r
  regmap.io.en_w  := regmap_en_w
  regmap.io.host_disconnect := io.host_disconnect
  regmap.io.sess_valid := io.a_valid
  regmap.io.sess_end := io.sess_end
  regmap.io.vbus_valid := io.vbus_valid
  regmap.io.rst := io.rst
  regmap.io.ld_dig := io.ld_dig
  regmap.io.rst_suspend := regmap_rst_suspend
  io.op_mode := regmap.info.op_mode
  io.utm_rst := regmap.info.utm_reset
  io.suspend_m := regmap.info.suspend_m

  /* Common signals. */
  val ulpi_dir_w = Wire(Bool())
  val tx_in_progress = WireInit(true.B)
  val tx_valid_w = WireInit(false.B)
  val tx_data_w  = WireInit(0.U(8.W))
  val ulpi_nxt_w = WireInit(false.B)
  val low_power_active = WireInit(!regmap.info.suspend_m)
  val stp1 = RegNext(io.stp)

  /* Low Power mode clock */
  val clk_gate = Module(new ClockGate)
  clk_gate.io.clk := clock
  clk_gate.io.enable := low_power_active
  io.clk := clk_gate.io.gclk

  /* Common circuits */
  def risingEdge(x: Bool) = x && !RegNext(x)

  val ulpi_data_in  = WireInit(0.U(dataWidth.W))
  val ulpi_data_out = WireInit(0.U(dataWidth.W))
  ulpi_data_in          := io.data_in
  io.data_out := ulpi_data_out
  io.oe       := io.nxt // These are the same thing.
  
  val state = RegInit(Idle)
  val next_state = RegInit(Idle) // Used for turnaround.

  val data_addr  = WireInit(ulpi_data_in(5, 0))
  val data_addr1 = RegNext(data_addr)

  io.tx_eop := (state === TxData && io.stp)

  // By default the LINK is driving data.
  ulpi_dir_w := (io.rx_active && !tx_in_progress)
  io.dir := ulpi_dir_w || low_power_active

  val txcmd_packet_type  = CmdCode(ulpi_data_in(7, 6))
  val txcmd_packet_type1 = RegNext(txcmd_packet_type)

  val rxcmd_packet = Wire(Vec(8, Bool()))
  rxcmd_packet(7) := false.B // Carkit mode is optional.
  rxcmd_packet(6) := io.ld_dig

  rxcmd_packet(5) := io.host_disconnect || (io.rx_active && io.rx_error)
  rxcmd_packet(4) := !io.host_disconnect && (io.rx_active)

  // See Section 3.8.1.2 in ULPI Specification, Revision 1.1
  rxcmd_packet(3) := io.a_valid || io.vbus_valid
  rxcmd_packet(2) := io.vbus_valid || (!io.vbus_valid && !io.sess_end && !io.a_valid)

  rxcmd_packet(1) := io.rx_linestate(1)
  rxcmd_packet(0) := io.rx_linestate(0)

  /* Low Power Mode Implementation */
  val (low_power_counter, low_power_wrap) = Counter(r=0 until 6 by 1, enable=low_power_active && io.stp, reset=(!io.stp))
  val low_power_message = Wire(Vec(8, Bool()))
  low_power_message(0) := io.rx_linestate(0)
  low_power_message(1) := io.rx_linestate(1)
  low_power_message(2) := false.B
  low_power_message(3) := regmap.io.interrupt
  low_power_message(4) := DontCare
  low_power_message(5) := DontCare
  low_power_message(6) := DontCare
  low_power_message(7) := DontCare

  /* FSM START */
  switch (state) {
    is (Idle) {
        // IDLE is somewhat like TXCMD in terms of state transitions, but the bus is idle.

        // Low Priority: TX Reg Cmd
        when (txcmd_packet_type === RegRead) {
            next_state := RegGet
            state := Turnaround
            regmap.io.en_r := true.B
            regmap.io.addr := data_addr
        }
        .elsewhen (txcmd_packet_type === RegWrite) {
            state := RegPut
        }

        // Med Priority: PHY Rx
        when (io.rx_active || regmap.io.interrupt) {
            state := RxCmd
            tx_in_progress := false.B
        }

        // High Priority: LINK Tx
        // The LINK doesn't need to do this, but it is also a defined behavior.
        when (io.stp) {
            state := TxCmd
        }

        when (low_power_active) {
            state := LowPower
        }
    }

    is (RxCmd) {
        tx_in_progress := false.B

        when (io.stp) {
            state := TxCmd
        }

        when (io.rx_active && io.rx_valid) {
            state := RxData
        }

        when (io.rx_active) {
            state := RxData
        } .elsewhen (io.rx_valid) {
            state := RxCmd
        } .otherwise {
            state := Idle
        }
        ulpi_data_out := rxcmd_packet.asUInt

        when (low_power_active) {
            state := LowPower
        }
    }

    is (TxCmd) {
        when (txcmd_packet_type === RegRead) {
            next_state := RegGet
            state := Turnaround
            regmap.io.en_r := true.B
            regmap.io.addr := data_addr
        }

        when (txcmd_packet_type === RegWrite) {
            state := RegPut
        }

        when (txcmd_packet_type === Special) {
            state := Idle
        }
        
        // Abort the transaction above
        when (io.rx_active) {
            next_state := RxCmd
            state := Turnaround
        }

        when (txcmd_packet_type === Transmit && data_addr === 0.U) { 
            state := TxData
            // Bug fix: nxt cannot be high this cycle. See ULPI Specification Revision 1.1, Section 3.8.2.2.
            tx_in_progress := true.B
        }
        .elsewhen (txcmd_packet_type === Transmit && data_addr =/= 0.U) {
            tx_valid_w := true.B
            ulpi_nxt_w := io.tx_ready
            tx_in_progress := true.B
            tx_data_w := ulpi_data_in
            state := TxData
        }

        when (low_power_active) {
            state := LowPower
        }
    }

    is (RxData) {
        tx_in_progress := false.B
        when (io.stp) {
            next_state := TxCmd
            state := Turnaround
        }
        .elsewhen (io.rx_valid) {
            state := RxData
            ulpi_data_out := io.rx_data
            ulpi_nxt_w := true.B
        }
        .elsewhen (io.rx_active) {
            state := RxCmd
            ulpi_data_out := io.rx_data
        }
        .otherwise {
            state := Idle
        }
    }

    is (TxData) {
        // If TX is ready, pull nxt
        ulpi_nxt_w := io.tx_ready || (data_addr1 === 0.U)  // Bug fix: nxt must be high in the cycle immediately following a NOPID TX CMD.
        tx_valid_w := !io.stp && (data_addr1 =/= 0.U) // Bug fix: Must not transmit a NOPID's PID.
        tx_in_progress := true.B
        
        when (io.stp) {
            state := Idle
            io.tx_eop := true.B
        }

        tx_data_w := ulpi_data_in
    }

    is (RegGet) {
        ulpi_data_out := regmap.io.dataOut

        when (io.rx_active) {
            state := RxCmd 
        }
        .otherwise {
            state := TxCmd
        }
    }

    is (RegPut) {
        regmap.io.en_w := true.B
        regmap_addr := data_addr1
        regmap_dataIn := ulpi_data_in

        /* Bug fix:
        The difference between RegGet and RegPut is that RegPut keeps dir low, so it needs a turnaround cycle.
        RegGet keeps the dir high, so it doesn't need a turnaround. */
        when (io.rx_active) {
            next_state := RxCmd
            state := Turnaround
        }
        .otherwise {
            state := TxCmd
        }
    }

    is (Turnaround) {
        state := next_state

        tx_in_progress := (next_state === TxCmd)
    }

    is (LowPower) {
        ulpi_data_out := low_power_message.asUInt
        when (low_power_counter === 5.U) {
            state := Idle
            regmap_rst_suspend := true.B
        }
    }
  }


  io.tx_valid := tx_valid_w
  io.nxt := ulpi_nxt_w
  io.tx_data := tx_data_w

  /* Signals for features not implemented by other blocks,
                           or implemented by blocks not present in the project. */
  //val _unimp_io = IO(new UlpiUnimplementedIO)
  //
  //_unimp_io.xcvr_select       := regmap.info.xcvr_select     
  //_unimp_io.term_select       := regmap.info.term_select
  //_unimp_io.dp_pulldown       := regmap.info.dp_pulldown 
  //_unimp_io.dm_pulldown       := regmap.info.dm_pulldown 
  //_unimp_io.drv_vbus          := regmap.info.drv_vbus    
  //_unimp_io.chrg_vbus         := regmap.info.chrg_vbus   
  //_unimp_io.dischrg_vbus      := regmap.info.dischrg_vbus
  //_unimp_io.fs_ls_serial_mode := DontCare
  //_unimp_io.tx_enable_n       := DontCare
  //_unimp_io.tx_se0            := DontCare
  //_unimp_io.tx_bitsuff_enable := DontCare
  //_unimp_io.drv_vbus_external := regmap.info.drv_vbus_external

  io.DEBUG := state
}