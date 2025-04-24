package blind_data_recovery

import chisel3._
import chisel3.util._

class AddDropFIFO(val depth: Int = 25) extends Module {
  val io = IO(new Bundle {
    // Input data bit
    val data_in  = Input(Bool())
    // Insert a bit (shift token right, write dummy bit)
    val insert   = Input(Bool())
     // Drop a bit (shift token left)
    val drop     = Input(Bool())
    // Corrected output bit
    val data_out = Output(Bool())
  })

  // Circular FIFO of 1-bit registers
  val fifo = RegInit(VecInit(Seq.fill(depth)(false.B)))

  // Token points to the current output cell
  // Start from center
  val token = RegInit((depth / 2).U(log2Ceil(depth).W))  

  // Input write pointer
  val write_ptr = RegInit(0.U(log2Ceil(depth).W))

  // Default: shift FIFO content
  when(!io.insert && !io.drop) {
    // Shift left: enqueue new bit at the head
    for (i <- (depth - 1) to 1 by -1) {
      fifo(i) := fifo(i - 1)
    }
    fifo(0) := io.data_in
  }.elsewhen(io.insert) {
    // Insert a dummy bit (flip of next token cell or just '1' if out of range)
    for (i <- (depth - 1) to 1 by -1) {
      fifo(i) := fifo(i - 1)
    }
    val nextBit = Mux(token + 1.U < depth.U, fifo(token + 1.U), true.B)
    // Invert the next bit to preserve edge
    fifo(0) := ~nextBit
    // Shift token right
    token := Mux(token < (depth - 1).U, token + 1.U, token)
  }.elsewhen(io.drop) {
    // Normal enqueue
    for (i <- (depth - 1) to 1 by -1) {
      fifo(i) := fifo(i - 1)
    }
    fifo(0) := io.data_in
    // Shift token left (drop bit)
    token := Mux(token > 0.U, token - 1.U, token)
  }

  // Output the token cell
  io.data_out := fifo(token)
}
