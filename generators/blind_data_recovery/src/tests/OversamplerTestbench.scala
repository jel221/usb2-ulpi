package blind_data_recovery

import chisel3._
import chisel3.util._

class OversamplerTestbench extends Module {
  val io = IO(new Bundle {
    val data_in = Input(Bool())
    val serial_clk_en = Input(Bool()) 
    val samples = Output(Vec(5, Bool()))
  })
  
  val oversampler = Module(new Oversampler())
  
  // Create a custom clock domain for the serial clock
  val serialClockDomain = Wire(Bool())
  serialClockDomain := clock.asBool && io.serial_clk_en
  
  oversampler.io.serial_clk := serialClockDomain.asClock
  oversampler.io.data_in := io.data_in
  io.samples := oversampler.io.samples
}