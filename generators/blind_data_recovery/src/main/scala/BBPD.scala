package blind_data_recovery

import chisel3._
import chisel3.util._

class PhaseSelector extends Module {
  val io = IO(new Bundle {
    // 5 samples per bit period
    val samples = Input(Vec(5, Bool()))
    // Pointer to the best sample
    val phase_pointer = Output(UInt(3.W))
  })

}