package utm

import chisel3._
import chisel3.util._
import chisel3.util.{switch, is}
import chisel3.experimental.Analog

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
    val clk = Input(Clock()) // 60 MHz
    val gclk = Output(Clock())
    val rst = Input(Reset()) 
    val utm_rst = Output(Reset()) // This resets everything but the interface/registers.

    val ulpi_data = Analog(dataWidth.W)
    
    val ulpi_dir = Output(Bool())
    val ulpi_stp = Input(Bool())
    val ulpi_nxt = Output(Bool())
    
    // This deliberately is not a Decoupled to match the interface for RX.
    val tx_valid = Output(Bool())
    val tx_ready = Input(Bool())
    val tx_data = Output(UInt(dataWidth.W))
    val tx_eop = Output(Bool())
    
    // No ready/valid interface for RX because
    // 1. The LINK should always be ready to receive data
    // 2. The specifications simply don't have a RX_READY for the reason above.
    val rx_valid = Input(Bool())
    val rx_data = Input(UInt(dataWidth.W))
    val rx_active = Input(Bool())
    val rx_error = Input(Bool())
    val rx_linestate = Input(UInt(2.W))

    val vbus_valid = Input(Bool())  
    val sess_end   = Input(Bool())
    val a_valid    = Input(Bool()) // Equivalent to UTMI SessValid.

    val host_disconnect = Input(Bool())
    val ld_dig = Input(Bool())     // Equivalent to UTMI ldGnd.

    val op_mode = Output(UInt(2.W))
    val suspend_m = Output(Bool()) 
  })
  
  /* Register map instantiation and interface definition. */
  val regmap = Module(new UlpiRegmap(vendorID=0xDEADBEEF, productID=0xBEEFDEAD)) // vendor/device-specific
  val regmap_info = IO(Flipped(new UlpiRegmapInfo()))
  val regmap_interface = IO(Flipped(new UlpiRegmapIO()))
  regmap_interface <> regmap.io
  regmap.io.clk := io.clk
  regmap.io.rst := io.rst
  regmap_info <> regmap.info

  /* Low Power mode clock */
  val clk_gate = Module(new ClockGateBlackBox)
  clk_gate.io.clk := io.clk
  clk_gate.io.enable := low_power_active
  io.gclk := clk_gate.io.gclk

  /* Common circuits */
  def risingEdge(x: Bool) = x && !RegNext(x)

  /* Note:
  I think most things here operate under the principle of "Good code documents itself."
  But I also believe people have a misplaced faith in their ability to write "good code".
  So I'm just going to write in comments as I'd like. */

  val ulpi_data_in = Wire(UInt(dataWidth.W))
  val ulpi_data_out = Wire(UInt(dataWidth.W))
  ulpi_data_in := io.ulpi_data
  io.ulpi_data := ulpi_data_out

  // Current state.
  val state = RegInit(Idle)
  // Next state after turnaround.
  val next_state = RegInit(Idle)

  val data_addr  = WireInit(ulpi_data_in(5, 0))
  val data_addr1 = RegNext(data_addr)
  data_addr1 := data_addr(5, 0)

  io.tx_eop := (state === TxData && io.ulpi_stp)

  // By default the LINK is driving data.
  val ulpi_dir_w = Wire(Bool())
  val tx_in_progress = Wire(Bool())
  val low_power_active = WireInit(regmap_info.suspend_m)

  ulpi_dir_w := (risingEdge(io.rx_active) && !tx_in_progress) || (state === Turnaround)
  io.ulpi_dir := ulpi_dir_w || low_power_active

  val txcmd_packet_type  = CmdCode(ulpi_data_in(7, 6))
  val txcmd_packet_type1 = RegNext(txcmd_packet_type)

  val rxcmd_packet = Wire(UInt(8.W))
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
  val (low_power_counter, low_power_wrap) = Counter(r=0 until 6 by 1, enable=low_power_active && io.ulpi_stp, reset=(!io.ulpi_stp))
  val low_power_message = Wire(UInt(4.W))
  low_power_message(1, 0) := io.rx_linestate
  low_power_message(2)    := false.B
  low_power_message(3)    := regmap_interface.interrupt

  /* FSM START */
  switch (state) {
    is (Idle) {
        // Low Priority: TX Reg Cmd
        when (txcmd_packet_type === RegRead || txcmd_packet_type === RegWrite) {
            state := TxCmd
            tx_in_progress := true.B
        }

        // Med Priority: PHY Rx
        when (io.rx_active || regmap_interface.interrupt) {
            state := RxCmd
        }

        // High Priority: LINK Tx
        when (txcmd_packet_type === Transmit) {
            state := TxCmd
            tx_in_progress := true.B
        }

        when (low_power_active) {
            state := LowPower
        }
    }

    is (RxCmd) {
        when (io.ulpi_stp) {
            state := TxCmd
            tx_in_progress := true.B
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
        ulpi_data_out := rxcmd_packet

        when (low_power_active) {
            state := LowPower
        }
    }

    is (TxCmd) {
        when (txcmd_packet_type1 === RegRead) {
            next_state := RegGet
            state := Turnaround
        }

        when (txcmd_packet_type1 ===  RegWrite) {
            state := RegPut
        }

        // Abort the transaction above
        when (io.rx_active) {
            state := RxCmd
        }

        when (txcmd_packet_type1 === Transmit && data_addr === 0.U) { 
            state := TxData
            // Bug fix: nxt cannot be high this cycle. See ULPI Specification Revision 1.1, Section 3.8.2.2.
            tx_in_progress := true.B
        }
        .elsewhen (txcmd_packet_type1 === Transmit && data_addr =/= 0.U) {
            io.tx_valid := true.B
            io.ulpi_nxt := io.rx_valid
            tx_in_progress := true.B
        }
        .elsewhen (txcmd_packet_type1 === Special) {
            state := Idle
        }

        when (low_power_active) {
            state := LowPower
        }
    }

    is (RxData) {
        when (io.ulpi_stp) {
            next_state := TxCmd
            state := Turnaround
        }
        .elsewhen (io.rx_valid) {
            state := RxData
            ulpi_data_out := io.rx_data
            io.ulpi_nxt := true.B
        }
    }

    is (TxData) {
        // If TX is ready, pull nxt
        io.ulpi_nxt := io.tx_ready || (data_addr1 === 0.U)  // Bug fix: nxt must be high in the cycle immediately following a NOPID TX CMD.
        io.tx_valid := !io.ulpi_stp && (data_addr1 =/= 0.U) // Bug fix: Must not transmit a NOPID's PID.
        tx_in_progress := true.B
        
        when (io.ulpi_stp) {
            state := Idle
            io.tx_eop := true.B
        }

        io.tx_data := ulpi_data_out
    }

    is (RegGet) {
        regmap_interface.en_r := true.B
        regmap_interface.addr := data_addr1
        ulpi_data_out := regmap_interface.dataOut

        when (io.rx_active) {
            state := RxCmd 
        }
        .otherwise {
            state := TxCmd
        }
    }

    is (RegPut) {
        regmap_interface.en_w := true.B
        regmap_interface.addr := data_addr1
        regmap_interface.dataIn := ulpi_data_in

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
    }

    is (LowPower) {
        io.ulpi_data := low_power_message
        when (low_power_counter === 5.U) {
            state := Idle
            regmap_interface.rst_suspend := true.B
        }
    }
  }

  /* Signals for features not implemented by other blocks,
                           or implemented by blocks not present in the project. */
  val unimp_io = IO(new UlpiUnimplementedIO)
  unimp_io <> regmap_info
}


