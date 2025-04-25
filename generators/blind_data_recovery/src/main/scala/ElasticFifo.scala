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

  // Instantiate the AsyncQueue with depth 16
  val fifo = Module(new AsyncQueue(16))

  // Connect write side logic (480 MHz clock)
  fifo.io.write_data := io.write_data
  fifo.io.write_clk := io.write_clk

  // Connect read side logic (RX Logic clock)
  fifo.io.read_clk := io.read_clk

  // Output signals
  io.read_data := fifo.io.read_data
  io.valid := fifo.io.valid
  io.empty := fifo.io.empty
  io.full := fifo.io.full
}
