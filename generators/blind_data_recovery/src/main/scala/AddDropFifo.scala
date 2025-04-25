package blind_data_recovery

import chisel3._
import chisel3.util._

/**
 * Chisel translation of the AD-FIFO from the USB 2.0 blind data recovery paper.
 * Modified to support optional low-latency mode by starting token at index 0.
 */
class AddDropFIFO(val depth: Int = 25, val tokenStart: Int = -1) extends Module {
  val io = IO(new Bundle {
    val data_in  = Input(Bool()) // serial input data bit
    val insert   = Input(Bool()) // insert a dummy bit (token moves right)
    val drop     = Input(Bool()) // drop a bit (token moves left)
    val data_out = Output(Bool()) // recovered output bit
  })

  // FIFO buffer of 1-bit registers
  val fifo = RegInit(VecInit(Seq.fill(depth)(false.B)))

  // Use tokenStart if provided, otherwise default to midpoint
  val tokenInit = if (tokenStart >= 0) tokenStart else depth / 2
  val token = RegInit(tokenInit.U(log2Ceil(depth).W))

  // FSM state for handling insert delay (2-cycle behavior)
  val sIdle :: sInsert1 :: sInsert2 :: Nil = Enum(3)
  val state = RegInit(sIdle)
  val insertedBit = Reg(Bool())

  // Default behavior: left shift
  val shiftedFifo = Wire(Vec(depth, Bool()))
  shiftedFifo(0) := io.data_in
  for (i <- 1 until depth) {
    shiftedFifo(i) := fifo(i - 1)
  }

  switch(state) {
    is(sIdle) {
      when(io.insert) {
        val nextBit = Mux(token + 1.U < depth.U, fifo(token + 1.U), true.B)
        insertedBit := ~nextBit // inverted for edge preservation
        state := sInsert1
        // Don't move token or shift yet
      }.elsewhen(io.drop) {
        // Drop current token bit: shift token left, enqueue new data
        fifo := shiftedFifo
        when(token > 0.U) { token := token - 1.U }
      }.otherwise {
        // Normal data enqueue
        fifo := shiftedFifo
      }
    }
    is(sInsert1) {
      // Write the dummy bit (inverted following cell)
      val insertShift = Wire(Vec(depth, Bool()))
      insertShift(0) := insertedBit
      for (i <- 1 until depth) {
        insertShift(i) := fifo(i - 1)
      }
      fifo := insertShift
      when(token < (depth - 1).U) { token := token + 1.U }
      state := sInsert2
    }
    is(sInsert2) {
      // Second cycle: normal enqueue resumes
      fifo := shiftedFifo
      state := sIdle
    }
  }

  io.data_out := fifo(token)
}