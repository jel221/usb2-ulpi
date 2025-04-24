package blind_data_recovery

import chisel3._
import chisel3.util._

class CRD extends Module {
  val io = IO(new Bundle {
    val serial_clk = Input(Clock())
    val reset = Input(Bool())
    val data = Input(Vec(5, Bool()))
    val CRD = Output(Bool())
    val ADD = Output(Bool())
    val DROP = Output(Bool())
  })

  withClockAndReset(io.serial_clk, io.reset) {
    val data_r     = RegInit(0.U(5.W))
    val data_2_r   = RegInit(0.U(5.W))
    val flag_r     = RegInit(0.U(5.W))
    val ctrl_r     = RegInit(0.U(3.W))
    val ADD_r      = RegInit(false.B)
    val DROP_r     = RegInit(false.B)

    val data_w     = io.data.asUInt
    val data_2_w   = data_r
    val flag_w     = Wire(UInt(5.W))
    val ctrl_w     = Wire(UInt(3.W))
    val ADD_w      = Wire(Bool())
    val DROP_w     = Wire(Bool())

    // Transition Detector
    flag_w := Mux(data_w === data_r, flag_r, data_w ^ Fill(5, data_r(4)))

    // Phase Detector
  ctrl_w := Mux(flag_r(0) === 1.U, "b010".U,
            Mux(flag_r(1) === 1.U, "b011".U,
            Mux(flag_r(2) === 1.U, "b100".U,
            Mux(flag_r(3) === 1.U, "b000".U,
            Mux(flag_r(4) === 1.U, "b001".U,
                ctrl_r)))))

    // Output Logic 
    when(ctrl_r(1) === ctrl_w(1) && ctrl_r(0) === ctrl_w(0) && ctrl_r(2) =/= ctrl_w(2)) {
      ADD_w := !ctrl_r(2)
      DROP_w := ctrl_r(2)
    } .otherwise {
      ADD_w := false.B
      DROP_w := false.B
    }

    // Sequential Logic
    when(io.reset) {
      data_r   := 0.U
      data_2_r := 0.U
      flag_r   := 0.U
      ctrl_r   := 0.U
      ADD_r    := false.B
      DROP_r   := false.B
    } .otherwise {
      data_r   := data_w
      data_2_r := data_2_w
      flag_r   := flag_w
      ctrl_r   := ctrl_w
      ADD_r    := ADD_w
      DROP_r   := DROP_w
    }

    // Output assignment
    io.CRD := data_2_r(ctrl_r)
    io.ADD := ADD_r
    io.DROP := DROP_r
  }
}
