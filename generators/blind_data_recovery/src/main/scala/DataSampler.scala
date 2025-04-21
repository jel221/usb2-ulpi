class DataSampler extends Module {
  val io = IO(new Bundle {
    // 5 oversampled data
    val samples = Input(Vec(5, Bool()))
    // Phase pointer
    val phase_pointer = Input(UInt(3.W))
    // Selected data bit
    val data_out = Output(Bool())
  })
}