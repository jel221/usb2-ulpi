package utm

import chisel3._
import chisel3.util._
import chisel3.util.{switch, is}


// UTM is an MMIO peripheral.

object UlpiPHY {
    object State extends ChiselEnum {
        val Idle, RxCmd, TxCmd, Turnaround, RxData, TxData, RegGet, RegPut = Value
        // 1. Idle: Dir is low and there is no data
        // 2. RxCmd: The PHY transmits data to the LINK.
        // 3. TxCmd: The LINK transmits data to the PHY.
        // 4. Turnaround: Self-explanatory.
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

    // TODO: Change this
    val ulpi_data_out = Output(UInt(dataWidth.W))
    val ulpi_data_in = Input(UInt(dataWidth.W))
    
    val ulpi_dir = Output(Bool())
    val ulpi_stp = Input(Bool())
    val ulpi_nxt = Output(Bool())
    
    val tx_valid = Output(Bool())
    val tx_ready = Input(Bool())
    val tx_data = Output(UInt(dataWidth.W))
    val tx_eop = Output(Bool())
    
    val rx_valid = Input(Bool())
    val rx_ready = Output(Bool())
    val rx_data = Input(UInt(dataWidth.W))
    val rx_active = Input(Bool())
    val rx_error = Input(Bool())
    val rx_linestate = Input(UInt(2.W))
  })

  /* Note:
  I think most things here operate under the principle of "Good code documents itself."
  But I also believe people have a misplaced faith in their ability to write "good code".
  So I'm just going to write in comments as I'd like. */

  // Current state.
  val state = RegInit(Idle)
  // Next state after turnaround.
  val next_state = RegInit(Idle)


  // By default the LINK is driving data.
  val dir1 = RegInit(false.B)
  io.ulpi_dir := dir1

  // The LINK should be ready for any number of bytes.
  io.rx_ready := (state === RxCmd || state === RxData)

  val txcmd_packet_type  = CmdCode(io.ulpi_data_in(7, 6))
  val txcmd_packet_type1 = RegNext(txcmd_packet_type)

  
  
  //val dir_rising_edge  = risingEdge(dir)
  //val dir_falling_edge = fallingEdge(dir)
  //val dir_edge         = dir_rising_edge || dir_falling_edge
//
  switch (state) {
    is (Idle) {
        // DIR MUST BE LOW IN IDLE.

        // Priority 1: LINK Tx
        when (io.ulpi_stp
                && txcmd_packet_type === Transmit) {
            state := TxCmd
        }

        // Priority 2: PHY Rx
        when (io.rx_valid) {
            next_state := RxCmd
            state := Turnaround
            dir1 := true.B
        }

        //Priority 3: TX Reg Cmd
        when (io.ulpi_stp
                && (txcmd_packet_type === RegRead || txcmd_packet_type === RegWrite)) {
            state := TxCmd
        }
    }

    is (RxCmd) {
        when (io.ulpi_stp) {
            next_state := TxCmd
            state := Turnaround
            dir1 := true.B
        }

        when (io.rx_valid) {
            state := RxCmd
        }

        // TODO:
        /*
        when (rx_active) {
            state := RxData
        } .elsewhen (io.rx_valid) {
            state := RxCmd
        } .otherwise {
            state := Idle
        }
        */

    }

    is (TxCmd) {
        when (txcmd_packet_type1 === RegRead) {
            next_state := RegGet
            state := Turnaround
            dir1 := true.B
        }

        when (txcmd_packet_type1 ===  RegWrite) {
            state := RegPut
        }

        // Abort the transaction above
        when (io.rx_valid) {
            dir1 := true.B
        }

        when (txcmd_packet_type1 === Transmit) {
            state := TxData
        }

        when (txcmd_packet_type1 === Special) {
            state := Idle
        }
    }

    is (RxData) {
        when (io.rx_valid) {
            state := RxData
        }
        when (io.ulpi_stp) {
            next_state := TxCmd
            state := Turnaround
        }
    }

    is (TxData) {
        when (io.ulpi_stp) {
            state := Idle // Potentially violating timing.
        }
    }

    is (Turnaround) {
        state := next_state
    }
  }
}


