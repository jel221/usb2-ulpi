package asyncqueue

import chisel3._
import chisel3.util._

case class ElasticFIFOParams(
  // FIFO depth
  depth: Int = 8,
  // Synchronization depth
  sync: Int = 3,
  // Whether this is safe for clock crossing
  safe: Boolean = true,
  // Narrowing the write path to reduce level shifters
  narrow: Boolean = false
)

class ElasticFIFO[T <: Data](gen: T, params: ElasticFIFOParams = ElasticFIFOParams()) extends Module {
  val io = IO(new Bundle {
    // Enqueue and dequeue interfaces
    val enq = Flipped(Decoupled(gen))  // Write side
    val deq = Decoupled(gen)           // Read side

    // Clock and reset domains
    val enq_clock = Input(Clock())
    val deq_clock = Input(Clock())
    val enq_reset = Input(Bool())
    val deq_reset = Input(Bool())
  })

  // FIFO buffer (using a register array)
  val ram = Mem(params.depth, gen)

  // Write pointer and read pointer
  val writePtr = RegInit(0.U(log2Ceil(params.depth).W))
  val readPtr = RegInit(0.U(log2Ceil(params.depth).W))

  // Synchronize read pointer from the write domain to the read domain
  val syncReadPtr = RegInit(0.U(log2Ceil(params.depth).W))
  syncReadPtr := ShiftRegister(writePtr, params.sync)

  // Gray encoding for pointers to avoid metastability
  val writeGray = writePtr ^ (writePtr >> 1)
  val readGray = readPtr ^ (readPtr >> 1)
  val syncReadGray = syncReadPtr ^ (syncReadPtr >> 1)

  // Write logic
  when(io.enq.valid && !isFull) {
    ram(writePtr) := io.enq.bits
    writePtr := writePtr + 1.U
  }

  // Read logic
  when(io.deq.ready && !isEmpty) {
    io.deq.bits := ram(readPtr)
    readPtr := readPtr + 1.U
  }

  // Full and empty flags
  def isFull: Bool = writeGray === (readGray + 1.U)
  def isEmpty: Bool = writePtr === readPtr

  // Valid/Ready handshaking
  io.enq.ready := !isFull
  io.deq.valid := !isEmpty

  // Synchronize the pointer across the clock domain
  io.deq.ready := !isFull
  io.enq.valid := !isEmpty
}

