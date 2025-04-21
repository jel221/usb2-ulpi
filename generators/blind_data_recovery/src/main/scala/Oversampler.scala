class Oversampler extends Module {
  val io = IO(new Bundle {
    // 2.4 GHz sampling clock
    val serial_clk = Input(Clock())
    // Serial data input
    val data_in = Input(Bool())
    // 5 samples per bit period
    val samples = Output(Vec(5, Bool()))
  })

  // 5 D flip-flops to store the oversampled data
  val dffs = Reg(Vec(5, Bool()))
  
  // Shift register logic
  for (i <- 0 until 5) {
    if (i == 0) {
      dffs(i) := RegNext(io.data_in, init = false.B)
    } else {
      dffs(i) := RegNext(dffs(i - 1), init = false.B)
    }
  }
  // Oversampled Data
  io.samples := dffs
}