class AddDropFIFO extends Module {
  val io = IO(new Bundle {
    val bitIn   = Input(UInt(8.W))
    val valid   = Input(Bool())
    val byteOut = Output(UInt(8.W))
  })

  // Simplified FIFO
  val fifo = Module(new Queue(UInt(8.W), 32))
  fifo.io.enq.valid := io.valid
  fifo.io.enq.bits := io.bitIn

  io.byteOut := fifo.io.deq.bits
  fifo.io.deq.ready := true.B
}
