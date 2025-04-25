package blind_data_recovery

import chisel3._
import chisel3.util._

class CRD extends Module {
  val io = IO(new Bundle {
    val reset = Input(Bool())
    val data  = Input(Vec(5, Bool()))
    val CRD   = Output(Bool())
    val ADD   = Output(Bool())
    val DROP  = Output(Bool())
  })

  // Registers
  val prev      = RegInit(0.U(5.W))       // previous raw sample
  val flag_r    = RegInit(0.U(5.W))       // transition flags
  val ctrl_r    = RegInit(0.U(3.W))       // phase selector state
  val ADD_r     = RegInit(false.B)        // add signal
  val DROP_r    = RegInit(false.B)        // drop signal

  // Wires for next-state logic
  val raw       = io.data.asUInt           // current 5× sample bus
  val flag_w    = Wire(UInt(5.W))
  val ctrl_w    = Wire(UInt(3.W))
  val ADD_w     = Wire(Bool())
  val DROP_w    = Wire(Bool())

  // Transition Detector: compare raw vs prev, capture flip locations
  flag_w := Mux(raw === prev, flag_r, raw ^ Fill(5, prev(4)))

  // Phase Selector / Error Detector: priority encode flag_r into 3-bit phase
  ctrl_w := Mux(flag_r(0) === 1.U, "b010".U,
            Mux(flag_r(1) === 1.U, "b011".U,
            Mux(flag_r(2) === 1.U, "b100".U,
            Mux(flag_r(3) === 1.U, "b000".U,
            Mux(flag_r(4) === 1.U, "b001".U,
                ctrl_r)))))

  // Add/Drop Logic: assert when phase flip without horizontal bit change
  when(ctrl_r(1) === ctrl_w(1) && ctrl_r(0) === ctrl_w(0) && ctrl_r(2) =/= ctrl_w(2)) {
    ADD_w  := !ctrl_r(2)
    DROP_w :=  ctrl_r(2)
  } .otherwise {
    ADD_w  := false.B
    DROP_w := false.B
  }

  // Sequential update: latch prev, flags, ctrl, add/drop
  when(io.reset) {
    prev   := 0.U
    flag_r := 0.U
    ctrl_r := 0.U
    ADD_r  := false.B
    DROP_r := false.B
  } .otherwise {
    prev   := raw
    flag_r := flag_w
    ctrl_r := ctrl_w
    ADD_r  := ADD_w
    DROP_r := DROP_w
  }

  // 1-Bit Delay + MUX: align data and ctrl by one cycle
  val delayed = RegNext(raw)
  io.CRD  := delayed(ctrl_r)    // use registered phase
  io.ADD  := ADD_r
  io.DROP := DROP_r
}
