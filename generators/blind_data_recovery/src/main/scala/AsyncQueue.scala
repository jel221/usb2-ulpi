package asyncqueue

import chisel3._
import chisel3.util._

case class ElasticFIFOParams(
  depth: Int = 16,   // FIFO depth (default 16 entries)
  sync: Int = 3,     // Synchronization depth (default 3)
  safe: Boolean = true, // Safe operation for clock crossing
  narrow: Boolean = false // Narrowing the write path to reduce level shifters
)

class ElasticFIFO extends Module {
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
  })

  // Internal FIFO buffer (RAM)
  val ram = Mem(16, Bool())  // 16 entries, 1 bit wide (for simplicity)

  // Write and read pointers (for FIFO depth 16)
  val writePtr = RegInit(0.U(4.W))  // 4 bits for 16 depth
  val readPtr = RegInit(0.U(4.W))

  // Synchronize the read pointer from write clock domain to the read clock domain
  val syncReadPtr = RegInit(0.U(4.W))
  syncReadPtr := ShiftRegister(writePtr, 3)

  // Gray encoding for pointer synchronization
  val writeGray = writePtr ^ (writePtr >> 1)
  val readGray = readPtr ^ (readPtr >> 1)
  val syncReadGray = syncReadPtr ^ (syncReadPtr >> 1)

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

  // Valid/Ready for the enqueue side (write side)
  io.write_data := !isFull
  io.valid := !isEmpty
}
