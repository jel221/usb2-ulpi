package blind_data_recovery

import chisel3._
import chisel3.util._
// import chisel3.util.AsyncQueue
import freechips.asyncqueue._

class AddDropFIFO extends Module {
  val io = IO(new Bundle {
    // Data to insert or drop (1-bit)
    val data_in = Input(Bool())
    // Insert signal: when to add a bit
    val insert = Input(Bool())
    // Drop signal: when to remove a bit
    val drop = Input(Bool())
    // Corrected data output (1-bit)
    val data_out = Output(Bool())
  })

  // Async FIFO with 25 cells (1-bit each) for insertion/drop operations
  val fifo = Module(new AsyncQueue(Bool(), 25))

  // Only enqueue when insert signal is high
  fifo.io.enq.bits := io.data_in
  fifo.io.enq.valid := io.insert

  // Ready to dequeue when drop signal is high
  fifo.io.deq.ready := io.drop

  // Output the data from the FIFO
  io.data_out := fifo.io.deq.bits
}
