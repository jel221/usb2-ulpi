package blind_data_recovery
import chisel3._

class Oversampler extends Module {
  val io = IO(new Bundle {
    // Serial data input
    val data_in = Input(Bool())
    // 5 samples per bit period
    val samples = Output(Vec(5, Bool()))
    // The clock signal used for oversampling
    val serial_clk = Input(Clock()) 
  })

  // 5 D flip-flops to store the oversampled data
  val dffs = withClockAndReset(io.serial_clk, reset) {
    RegInit(VecInit(Seq.fill(5)(false.B)))
  }
  
  withClock(io.serial_clk) {
    // Shift register logic
    for (i <- 0 until 5) {
      if (i == 0) {
        dffs(i) := RegNext(io.data_in, init = false.B)
      } else {
        dffs(i) := RegNext(dffs(i - 1), init = false.B)
      }
    }
  }
  // Oversampled Data
  io.samples := dffs
}