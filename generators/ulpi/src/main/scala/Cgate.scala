package utm

import chisel3._
import chisel3.util._
import chisel3.experimental._

class ClockGateIO extends Bundle {
  val clk       = Input(Clock())
  val enable    = Input(Bool())
  val gclk = Output(Clock())
}

class ClockGateBlackBox extends BlackBox with HasBlackBoxPath {
  val io = IO(new ClockGateIO)

  // Set the path to the Verilog source file
  addPath("src/main/resources/Cgate.v")
}