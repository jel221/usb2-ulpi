package blind_data_recovery

import chisel3._
import chisel3.util._

class BlindDataRecovery extends Module {
  val io = IO(new Bundle {
    val serial_clk = Input(Clock())     // High-speed sampling clock (e.g., 2.4 GHz)
    val logic_clk  = Input(Clock())     // Lower-speed logic clock
    val reset      = Input(Bool())      // System reset
    val data_in    = Input(Bool())      // Serial data input
    val out_valid  = Output(Bool())     // Indicates if data_out is valid
    val data_out   = Output(Bool())     // Deserialized output (placeholder)
  })

  // Instantiate oversampler and CRD
  val oversampler = Module(new Oversampler())
  val crd = Module(new CRD())

  // Connect clocks to submodules
  oversampler.io.serial_clk := io.serial_clk

  // Connect inputs
  oversampler.io.data_in := io.data_in

  crd.io.data := oversampler.io.samples
  crd.io.reset := io.reset

  // Add Drop Fifo

  // 25-cell AD-FIFO
  val addDrop = Module(new AddDropFIFO(25))

  // // Recovered bit from CRD
  // addDrop.io.data_in := crd.io.data
  // // Insert signal from CRD logic
  // addDrop.io.insert := crd.io.insert
  // // Drop signal from CRD logic
  // addDrop.io.drop := crd.io.drop
  // // Output from AD-FIFO
  // io.data_out := addDrop.io.data_out
  // io.out_valid := true.B

  // TODO: Next step is to use the CDR, ADD, DROP signals

  // Placeholder output
  io.out_valid := false.B
  io.data_out := false.B
}
