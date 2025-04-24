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

  // Instantiate Elastic Fifo for crossing clock domains between 2.4 GHz and 480 MHz
  val elasticFifo = Module(new ElasticFIFO())

  // Connect CRD to ElasticFIFO (write side)
  elasticFifo.io.write_data := crd.io.CRD   
  elasticFifo.io.write_clk := io.serial_clk  
  // elasticFifo.io.valid := crd.io.valid  
  // TODO: complete elastic fifo

  // TODO: Next step is to use the CDR, ADD, DROP signals


  // Placeholder output
  io.out_valid := false.B
  io.data_out := false.B
}
