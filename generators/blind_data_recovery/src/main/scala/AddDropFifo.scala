class AddDropFIFO extends Module {
  val io = IO(new Bundle {
    val data_in = Input(Bool())    // Data to insert or drop
    val insert = Input(Bool())     // Insert signal: when to add a bit
    val drop = Input(Bool())       // Drop signal: when to remove a bit
    val data_out = Output(Bool())  // Corrected data output
  })

  // Circular buffer (FIFO) with 25 cells, each holding 1-bit data
  val fifo = RegInit(VecInit(Seq.fill(25)(false.B))) // 25-bit FIFO
  val token_ptr = RegInit(0.U(5.W)) // Token pointer for active cell (5-bit wide)

  // Insertion logic
  when(io.insert) {
    fifo(token_ptr) := io.data_in // Insert new data at the current token position
    token_ptr := token_ptr + 1.U  // Move the token pointer to the next cell
  }

  // Dropping logic
  when(io.drop) {
    // Drop the current data by copying the next cell's data
    fifo(token_ptr) := fifo(token_ptr + 1.U)
    token_ptr := token_ptr + 1.U  // Move the token pointer to the next cell
  }

  // Output the data at the token pointer position
  io.data_out := fifo(token_ptr)
}
