package blind_data_recovery

import chisel3._
import chisel3.util._

import chisel3.experimental.AsyncQueue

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
    // Data valid signal
    val valid = Output(Bool())
    // FIFO empty signal
    val empty = Output(Bool())
    // FIFO full signal
    val full = Output(Bool())
  })

  // Async FIFO to bridge the two clock domains (1 bit per cycle)
  // There are 16 entries and it is 1-bit wide
  val fifo = Module(new AsyncQueue(Bool(), 16))

  // Write side logic (480 MHz clock)
  fifo.io.enq.bits := io.write_data
  fifo.io.enq.valid := true.B

  // Read side logic (RX Logic clock)
  fifo.io.deq.ready := true.B

  // Output the results
  io.read_data := fifo.io.deq.bits
  io.valid := fifo.io.deq.valid
  io.empty := fifo.io.empty
  io.full := fifo.io.full

  // Connect write and read clocks to the AsyncQueue
  fifo.clock := io.write_clk
  fifo.io.enq.clock := io.write_clk
  fifo.io.deq.clock := io.read_clk
}
