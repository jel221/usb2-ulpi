// import chisel3._
// import chiseltest._
// import org.scalatest.flatspec.AnyFlatSpec
// import asyncqueue._

// class AsyncQueueTest extends AnyFlatSpec with ChiselScalatestTester {

//   test(new AsyncQueue(4)) { c =>
//     val testData = Seq(0x12, 0x34, 0x56, 0x78)

//     // Write side (simulate faster clock)
//     for ((data, cycle) <- testData.zipWithIndex) {
//       c.io.enq.valid.poke(true.B)
//       c.io.enq.bits.poke(data.U)
//       c.io.deq.ready.poke(false.B)
//       c.clock.step(1)
//     }

//     // Read side (simulate delayed clock)
//     c.io.enq.valid.poke(false.B)
//     for (_ <- 0 until testData.length) {
//       c.io.deq.ready.poke(true.B)
//       c.clock.step(2) // Simulate delay between reads
//       println(s"Got ${c.io.deq.bits.peek().litValue}")
//     }
//   }


// }
