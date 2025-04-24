package blind_data_recovery

import chisel3._
import chisel3.util._

class Deserializer extends Module {
  val io = IO(new Bundle {
    val serial_in = Input(Bool())           // Serial input bit
    val byte_out = Output(UInt(8.W))        // Output 8-bit parallel byte
    val byte_valid = Output(Bool())         // Signal indicating a complete byte
  })

  val shiftReg = RegInit(0.U(8.W))          // Shift register
  val bitCounter = RegInit(0.U(4.W))        // Counts up to 8
  val validReg = RegInit(false.B)           // Byte valid flag

  io.byte_out := shiftReg
  io.byte_valid := validReg

  // Shift in LSB first: serial_in goes into the MSB side of shiftReg
  shiftReg := (io.serial_in.asUInt << bitCounter) | shiftReg
  bitCounter := bitCounter + 1.U

  when(bitCounter === 7.U) {
    validReg := true.B
    bitCounter := 0.U
  }.otherwise {
    validReg := false.B
  }
}
