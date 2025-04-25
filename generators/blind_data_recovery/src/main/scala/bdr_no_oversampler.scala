package blind_data_recovery

import chisel3._
import chisel3.util._

class BlindDataRecoveryNoOversampler extends Module {
  val io = IO(new Bundle {
    val logic_clk  = Input(Clock())     // Lower-speed logic clock
    val reset      = Input(Bool())      // System reset
    val data_in    = Input(Bool())      // Serial data input
    val out_valid  = Output(Bool())     // Indicates if data_out is valid
    val data_out   = Output(Bool())     // Deserialized output (placeholder)
  })

  // // Instantiate oversampler and CRD
  // val oversampler = Module(new Oversampler())
  // val crd = Module(new CRD())

  // Coarse Recovery Detector (CRD)
  val crd = Module(new CRD())
  crd.io.data := io.data_in
  crd.io.reset := io.reset

  // 25-cell AD-FIFO
  val addDrop = Module(new AddDropFIFO(25))
  addDrop.io.data_in := crd.io.CRD
  addDrop.io.insert := crd.io.ADD
  addDrop.io.drop := crd.io.DROP

  // Outputs
  io.data_out := addDrop.io.data_out
  io.out_valid := true.B 
  
}
