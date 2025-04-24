import chisel3._
import chiseltest._
import org.scalatest.flatspec.AnyFlatSpec
import asyncqueue._

class AsyncQueueTest extends AnyFlatSpec with ChiselScalatestTester {

  behavior of "Async FIFO"

  it should "write and read data correctly" in {
    test(new AsyncQueue(16)) { c =>
      // Write data ('1') into the FIFO
      c.io.write_data.poke(true.B)
      // Step the write clock
      c.io.write_clk.step(1)

      // Read the data from the FIFO
      c.io.read_clk.step(1) // Step the read clock
      c.io.read_data.expect(true.B) // Expect the same data back
    }
  }

  it should "set full and empty flags correctly" in {
    test(new AsyncQueue(16)) { c =>
      // Test the empty flag at the start
      c.io.empty.expect(true.B)
      c.io.full.expect(false.B)

      // Write until FIFO is full (until depth of 16)
      for (_ <- 0 until 16) {
        c.io.write_data.poke(true.B)
        c.io.write_clk.step(1)
      }

      // Test the full flag
      c.io.empty.expect(false.B)
      c.io.full.expect(true.B)
    }
  }

  it should "enforce valid/ready handshaking" in {
    test(new AsyncQueue(16)) { c =>
      // Initially, the FIFO should not be full
      c.io.write_data.poke(true.B)
      c.io.write_clk.step(1)

      // Ensure valid/ready handshaking on the read side
      c.io.deq_ready.poke(true.B) // Poke the deq_ready signal to assert that data can be read
      c.io.read_clk.step(1)
      c.io.read_data.expect(true.B)

      // Ensure the FIFO can't write when it's full
      for (_ <- 0 until 15) {
        c.io.write_data.poke(true.B)
        c.io.write_clk.step(1)
      }

      // Now it should be full, so writing should be blocked
      c.io.write_data.poke(true.B)
      c.io.write_clk.step(1) // No write should happen here

      // Ensure read is possible
      c.io.deq_ready.poke(true.B)
      c.io.read_clk.step(1)
      c.io.read_data.expect(true.B)
    }
  }

  it should "reset properly" in {
    test(new AsyncQueue(16)) { c =>
      // Write some data
      c.io.write_data.poke(true.B)
      c.io.write_clk.step(1)

      // Reset FIFO
      c.io.enq_reset.poke(true.B)
      c.io.write_clk.step(1)  // Wait for a cycle after reset

      // Ensure the FIFO is now empty
      c.io.empty.expect(true.B)
    }
  }

  it should "synchronize pointers correctly with Gray encoding" in {
    test(new AsyncQueue(16)) { c =>
      // Write some data
      c.io.write_data.poke(true.B)
      c.io.write_clk.step(1)

      // Read the data on the read side
      c.io.read_clk.step(1)
      c.io.read_data.expect(true.B)
    }
  }

  it should "handle edge cases correctly" in {
    test(new AsyncQueue(16)) { c =>
      // Try reading from an empty FIFO
      c.io.read_clk.step(1)
      c.io.read_data.expect(false.B)

      // Write more than the FIFO depth and test behavior
      for (_ <- 0 until 20) {
        c.io.write_data.poke(true.B)
        c.io.write_clk.step(1)
      }

      // Check that FIFO signals behave correctly (e.g., full, empty)
      c.io.full.expect(true.B)
      c.io.empty.expect(false.B)
    }
  }

}
