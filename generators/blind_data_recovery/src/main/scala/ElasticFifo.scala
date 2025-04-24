package blind_data_recovery

import chisel3._
import chisel3.util._

import asyncqueue._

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

  // Instantiating the ElasticFIFO with 16 entries
  // val fifo = Module(new ElasticFIFO(Bool(), 16))
  val fifo = Module(new ElasticFIFO(Bool(), ElasticFIFOParams(depth = 16)))

  // FIFO write data
  fifo.io.enq.bits := io.write_data

  // Only insert when FIFO is not full
  fifo.io.enq.valid := !fifo.io.full

  // FIFO read side
  fifo.io.deq.ready := true.B // Always ready to consume data from FIFO

  // Connecting the output data
  io.read_data := fifo.io.deq.bits
  io.valid := fifo.io.deq.valid
  io.empty := fifo.io.empty
  io.full := fifo.io.full

  // Connect write and read clocks to the FIFO module
  fifo.clock := io.write_clk
  fifo.io.enq.clock := io.write_clk
  fifo.io.deq.clock := io.read_clk
}
