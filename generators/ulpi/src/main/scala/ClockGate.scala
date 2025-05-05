package utm

import chisel3._
import chisel3.util._
import chisel3.experimental._

class ClockGateIO extends Bundle {
  val clk       = Input(Clock())
  val enable    = Input(Bool())
  val gclk = Output(Clock())
}

class ClockGate extends BlackBox with HasBlackBoxResource {
  val io = IO(new ClockGateIO)

  addResource("/vsrc/ClockGate.v")
}