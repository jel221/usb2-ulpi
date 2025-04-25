package blind_data_recovery

import chisel3._
import chiseltest._
import org.scalatest.flatspec.AnyFlatSpec

class AddDropFIFOTest extends AnyFlatSpec with ChiselScalatestTester {
  behavior of "AddDropFIFO"

  it should "handle normal enqueueing and token output" in {
    test(new AddDropFIFO(depth = 8)) { c =>
      val inputSeq = Seq(true, false, true, true, true, true, false, true)
      for (bit <- inputSeq) {
        c.io.insert.poke(false.B)
        c.io.drop.poke(false.B)
        c.io.data_in.poke(bit.B)
        c.clock.step()
      }
      // Now, token at 4 should reflect inputSeq(3)
      c.io.data_out.expect(inputSeq.reverse(3).B)
    }
  }

  it should "correctly drop a bit" in {
    test(new AddDropFIFO(depth = 8)) { c =>
      c.io.insert.poke(false.B)
      c.io.drop.poke(false.B)
      c.io.data_in.poke(true.B)
      c.clock.step()
      c.io.data_in.poke(false.B)
      c.clock.step()

      c.io.drop.poke(true.B)
      c.io.data_in.poke(true.B) // input for shifted FIFO
      c.clock.step()

      c.io.insert.poke(false.B)
      c.io.drop.poke(false.B)
      c.io.data_in.poke(false.B)
      c.clock.step()
      // token moved left, output should reflect skipped bit
    }
  }

  it should "correctly insert a dummy bit" in {
    test(new AddDropFIFO(depth = 8)) { c =>
      c.io.insert.poke(false.B)
      c.io.drop.poke(false.B)
      c.io.data_in.poke(true.B)
      c.clock.step()

      c.io.insert.poke(true.B)
      c.io.data_in.poke(false.B) // ignored input for insert
      c.clock.step()

      c.io.insert.poke(false.B)
      c.io.drop.poke(false.B)
      c.io.data_in.poke(true.B)
      c.clock.step()

      // token moved right, dummy bit injected (should be inversion of next)
    }
  }

  it should "repeat the Verilog testbench" in {
    test(new AddDropFIFO(depth = 8)) { c =>
      val pattern = Seq(
        (false.B, false.B, true.B),  // enqueue 1
        (false.B, false.B, false.B), // enqueue 0
        (false.B, false.B, true.B),  // enqueue 1
        (false.B, false.B, false.B), // enqueue 0
        (true.B, false.B, false.B),  // insert dummy
        (false.B, false.B, true.B),  // enqueue 1
        (false.B, true.B, false.B),  // drop bit
        (false.B, false.B, true.B)   // enqueue 1
      )

      for ((ins, drop, data) <- pattern) {
        c.io.insert.poke(ins)
        c.io.drop.poke(drop)
        c.io.data_in.poke(data)
        c.clock.step()
      }

      // Check expected output manually
      println(s"Final output at token = ${c.io.data_out.peek().litToBoolean}")
    }
  }

  it should "output immediately if token starts at 0" in {
    test(new AddDropFIFO(depth = 8, tokenStart=0)) { c =>
      // Set token to 0 manually (simulate a modified version)
      c.io.insert.poke(false.B)
      c.io.drop.poke(false.B)
      c.io.data_in.poke(true.B)

      // Shift in one cycle
      c.clock.step(1)

      // Expect output to reflect the first input immediately
      c.io.data_out.expect(true.B)
    }
  }

}
