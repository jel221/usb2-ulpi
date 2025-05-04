package utm

import chisel3._
import chisel3.util._
import chisel3.util.{switch, is}
import chisel3.experimental.Analog

/* These are features not implemented by other blocks,
                   or implemented by blocks not present in the project. */
class UlpiUnimplementedIO extends Bundle {
    val xcvr_select         = Output(UInt(2.W))
    val term_select         = Output(Bool())
    val op_mode             = Output(UInt(2.W))
    val ld_pullup           = Input(Bool())
    val ld_dig              = Input(Bool())
    val dp_pulldown         = Output(Bool())
    val dm_pulldown         = Output(Bool())
    val drv_vbus            = Output(Bool())
    val chrg_vbus           = Output(Bool()) 
    val dischrg_vbus        = Output(Bool())    
    val a_valid             = Input(Bool())     
    val vbus_valid          = Input(Bool())  
    val sess_end            = Input(Bool())
    val fs_ls_serial_mode   = Output(Bool())         
    val tx_enable_n         = Output(Bool())     
    val tx_se0              = Output(Bool())    
    val rx_dp               = Input(Bool())    
    val rx_dm               = Input(Bool())   
    val rx_rcv              = Input(Bool())    
    val tx_bitsuff_enable   = Output(Bool())
    val drv_vbus_external   = Output(Bool())
    val vbus_valid_external = Input(Bool())
}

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
    val rst = Input(Reset()) 
    val utm_rst = Output(Reset()) // This resets everything but the interface/registers.

    val ulpi_data = Analog(dataWidth.W)
    
    val ulpi_dir = Output(Bool())
    val ulpi_stp = Input(Bool())
    val ulpi_nxt = Output(Bool())
    
    val tx_valid = Output(Bool())
    val tx_ready = Input(Bool())
    val tx_data = Output(UInt(dataWidth.W))
    val tx_eop = Output(Bool())
    
    val rx_valid = Input(Bool())
    // val rx_ready = Output(Bool()) No need for an RX READY.
    val rx_data = Input(UInt(dataWidth.W))
    val rx_active = Input(Bool())
    val rx_error = Input(Bool())
    val rx_linestate = Input(UInt(2.W))
    val vbus_state = Input(UInt(2.W))
    val host_disconnect = Input(Bool())
    val ldGnd = Input(Bool())

    val suspend_m = Output(Bool())
  })

  /* Defining new Clock domains */
  //val gated_clk_en = WireInit(!regmap_info.suspend_m)
  //val gated_clk = ClockGate(io.clk, gated_clk_en)
  // This feature is present in a pre-release version of Chisel.

  val regmap = Module(new UlpiRegmap(vendorID=0xDEADBEEF, productID=0xBEEFDEAD)) // vendor/device-specific
  val regmap_info = IO(Flipped(new UlpiRegmapInfo()))
  val regmap_interface = IO(Flipped(new UlpiRegmapIO()))
  regmap_interface <> regmap.io
  regmap.io.clk := io.clk
  regmap.io.rst := io.rst
  regmap_info <> regmap.info

  /* Common circuits */
  def risingedge(x: Bool) = x && !RegNext(x)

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

  val prev_data = RegInit(0.U(8.W))
  prev_data := ulpi_data_in
  val prev_data_addr = Wire(0.U(6.W))
  prev_data_addr := prev_data(5, 0)

  io.tx_eop := (state === TxData && io.ulpi_stp)

  // By default the LINK is driving data.
  val ulpi_dir_w = Wire(Bool())
  val tx_in_progress = RegInit(false.B)
  val low_power_active = WireInit(regmap_info.suspend_m)

  ulpi_dir_w := risingedge(io.rx_active) && !tx_in_progress // TODO
  io.ulpi_dir := ulpi_dir_w || low_power_active

  // Turnaround latch.
  val turnaround = Wire(Bool())
  turnaround := risingedge(ulpi_dir_w)

  val txcmd_packet_type  = CmdCode(ulpi_data_in(7, 6))
  val txcmd_packet_type1 = RegNext(txcmd_packet_type)

  val rxcmd_packet = Wire(UInt(8.W))
  rxcmd_packet(7) := false.B // Carkit mode is optional.
  rxcmd_packet(6) := io.ldGnd

  rxcmd_packet(5) := io.host_disconnect || (io.rx_active && io.rx_error)
  rxcmd_packet(4) := !io.host_disconnect && (io.rx_active)

  rxcmd_packet(3) := io.vbus_state(1)
  rxcmd_packet(2) := io.vbus_state(0)

  rxcmd_packet(1) := io.rx_linestate(1)
  rxcmd_packet(0) := io.rx_linestate(0)

  /* Low Power Mode Implementation */
  val (low_power_counter, low_power_wrap) = Counter(r=0 until 6 by 1, enable=low_power_active && io.ulpi_stp, reset=(!io.ulpi_stp))
  val low_power_message = Wire(UInt(4.W))
  low_power_message(1, 0) := io.rx_linestate
  low_power_message(2)    := false.B
  low_power_message(3)    :=   (regmap_info.host_disconnect_rise
                              || regmap_info.vbus_valid_rise     
                              || regmap_info.sess_valid_rise     
                              || regmap_info.sess_end_rise       
                              || regmap_info.ld_gnd_rise    
                               )
  /* FSM START */
  switch (state) {
    is (Idle) {
        // Low Priority: TX Reg Cmd
        when (txcmd_packet_type === RegRead || txcmd_packet_type === RegWrite) {
            state := TxCmd
            tx_in_progress := true.B
        }

        // Med Priority: PHY Rx
        when (io.rx_active) {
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

        when (txcmd_packet_type1 === Transmit) {
            state := TxData
            io.tx_valid := true.B
        }

        when (txcmd_packet_type1 === Special) {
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
        io.ulpi_nxt := io.tx_ready // If TX is ready, pull nxt

        when (io.ulpi_stp) {
            state := Idle // Potentially violating timing.
            io.tx_eop := true.B
            io.tx_valid := false.B 
        }
        .otherwise {
            io.tx_valid := true.B
        }
    }

    is (RegGet) {
        regmap_interface.en_r := true.B
        regmap_interface.addr := prev_data_addr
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
        regmap_interface.addr := prev_data_addr
        regmap_interface.dataIn := ulpi_data_in

        /* 
        Debugged:
        The difference between RegGet and RegPut is that RegPut keeps dir low, so it needs a turnaround cycle.
        RegGet keeps the dir high, so it doesn't need a turnaround.
        */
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

}


