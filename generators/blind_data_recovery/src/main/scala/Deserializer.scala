class Deserializer extends Module {
  val io = IO(new Bundle {
    // Serial input data
    val serial_in = Input(Bool())
    // 8-bit parallel output
    val byte_out = Output(UInt(8.W))
    // Byte ready signal
    val byte_ready = Output(Bool())
  })
}