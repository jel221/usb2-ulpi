class ElasticFIFO(width: Int) extends Module {
  val io = IO(new Bundle {
    val writeClock = Input(Clock())
    val readClock  = Input(Clock())
    val enq = Flipped(Decoupled(UInt(width.W)))
    val deq = Decoupled(UInt(width.W))
  })

  val fifo = Module(new AsyncQueue(UInt(width.W)))
  fifo.io.enq_clock := io.writeClock
  fifo.io.deq_clock := io.readClock

  fifo.io.enq.valid := io.enq.valid
  fifo.io.enq.bits := io.enq.bits
  io.enq.ready := fifo.io.enq.ready

  io.deq.valid := fifo.io.deq.valid
  io.deq.bits := fifo.io.deq.bits
  fifo.io.deq.ready := io.deq.ready
}
