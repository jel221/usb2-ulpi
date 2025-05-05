package utm

import chisel3._
import chisel3.util._
import chisel3.experimental._

class DLatchIO extends Bundle {
  val d  = Input(Bool())
  val en = Input(Bool())
  val q  = Output(Bool())
}

class DLatchBlackBox extends BlackBox with HasBlackBoxResource {
  val io = IO(new DLatchIO)

  addResource("/vsrc//DLatch.v")
}