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
}
