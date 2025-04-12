package blind_data_recovery

import chisel3._
import chisel3.util._

class BlindDataRecoveryBlackBox extends BlackBox with HasBlackBoxResource {
  val io = IO(new Bundle {
    val clock    = Input(Clock())
    val data_in  = Input(Bool())
    val reset    = Input(Bool())
    val data_out = Output(Bool())
  })
}
