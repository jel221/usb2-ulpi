package asyncqueue

import chisel3._
import chisel3.util._

class AsyncQueue(depth: Int) extends Module {
  require(depth > 0 && isPow2(depth), "FIFO depth must be a positive power of 2")

  val io = IO(new Bundle {
    // Write clock (480 MHz)
    val write_clk = Input(Clock())
    // Read clock (RX Logic clock)
    val read_clk = Input(Clock())
    // Data to write (1 bit)
    val write_data = Input(Bool())
    // Data to read (1 bit)   
    val read_data = Output(Bool())
    // FIFO empty signal
    val empty = Output(Bool())
    // FIFO full signal
    val full = Output(Bool())
    // Valid signal for the read data
    val valid = Output(Bool())
    // Enqueue reset signal
    val enq_reset = Input(Bool())  // Add this for resetting the enqueue side
    // Dequeue ready signal
    val deq_ready = Output(Bool()) // Ready signal for dequeue side
  })

  // Internal FIFO buffer (1-bit wide, parametrized depth)
  val ram = Mem(depth, Bool())  // Use parametrized depth

  // Write and read pointers (log2(depth) bits for depth)
  val writePtr = RegInit(0.U(log2Ceil(depth).W))  // Log2 of the depth to get the required bits
  val readPtr = RegInit(0.U(log2Ceil(depth).W))

  // Synchronize the read pointer from write clock domain to the read clock domain
  val syncReadPtr = RegInit(0.U(log2Ceil(depth).W))
  syncReadPtr := ShiftRegister(writePtr, 3)

  // Gray encoding for pointers to avoid metastability
  val writeGray = writePtr ^ (writePtr >> 1)
  val readGray = readPtr ^ (readPtr >> 1)
  val syncReadGray = syncReadPtr ^ (syncReadPtr >> 1)

  // Initialize read_data to 0 at the beginning
  io.read_data := false.B // Default initialization
  
  // Write logic: Enqueue data into FIFO if not full
  when(io.write_data.asBool && !isFull) {
    ram(writePtr) := io.write_data
    writePtr := writePtr + 1.U
  }

  // Read logic: Dequeue data from FIFO if not empty
  when(io.valid && !isEmpty) {
    io.read_data := ram(readPtr)
    readPtr := readPtr + 1.U
  }

  // Full and empty flags
  def isFull: Bool = writeGray === (readGray + 1.U)
  def isEmpty: Bool = writePtr === readPtr

  // Valid/Ready handshaking
  io.valid := !isEmpty
  io.full := isFull
  io.empty := isEmpty

  // Enqueue reset: Reset FIFO when `enq_reset` is asserted
  when(io.enq_reset) {
    writePtr := 0.U
    readPtr := 0.U
  }

  // Dequeue Ready: Assert if the FIFO is not empty
  io.deq_ready := !isEmpty
}
