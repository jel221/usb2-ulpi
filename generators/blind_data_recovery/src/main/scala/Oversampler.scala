package blind_data_recovery

import chisel3._
import chisel3.util._

class Oversampler extends Module {
  val io = IO(new Bundle {
    val serial_clk = Input(Clock())           // Now passed in as IO
    val data_in    = Input(Bool())
    val samples    = Output(Vec(5, Bool()))
  })

  // Register array to hold oversampled bits
  val dffs = withClockAndReset(io.serial_clk, reset) {
    RegInit(VecInit(Seq.fill(5)(false.B)))
  }

  withClock(io.serial_clk) {
    // Shift register logic
    for (i <- 0 until 5) {
      if (i == 0) {
        dffs(i) := io.data_in
      } else {
        dffs(i) := dffs(i - 1)
      }
    }
  }

  // Output oversampled data
  io.samples := dffs
}
