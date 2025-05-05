package utm

import chisel3._
import chisel3.util._
import chisel3.experimental._

class TristateBusIO(dataWidth: Int) extends Bundle {
  val oe        = Input(Bool())
  val data_out  = Input(UInt(dataWidth.W))
  val data_in   = Output(UInt(dataWidth.W))
  val bus       = Output(UInt(dataWidth.W))// FIXME Analog(dataWidth.W)
}

class TristateBusBlackBox(dataWidth: Int) extends BlackBox with HasBlackBoxResource {
  val io = IO(new TristateBusIO(dataWidth))

  addResource("/vsrc/TristateBus.v")
}