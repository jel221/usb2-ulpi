// import chisel3._
// import chiseltest._
// import org.scalatest.flatspec.AnyFlatSpec
// import blind_data_recovery._

// class CRDTest extends AnyFlatSpec with ChiselScalatestTester {
//   behavior of "CRD"

//   it should "initialize properly on reset" in {
//     test(new CRD) { c =>
//       c.io.reset.poke(true.B)
//       c.clock.step(1)
//       c.io.reset.poke(false.B)

//       // Should all be 0 after reset
//       c.io.CRD.expect(false.B)
//       c.io.ADD.expect(false.B)
//       c.io.DROP.expect(false.B)
//     }
//   }

//   it should "detect transitions and assert ADD/DROP correctly" in {
//     test(new CRD) { c =>
//       def applyData(value: Int): Unit = {
//         c.io.data.poke(value.U)
//         c.clock.step(1)
//       }

//       // Reset first
//       c.io.reset.poke(true.B)
//       c.clock.step(1)
//       c.io.reset.poke(false.B)

//       // Cycle 1: initial data
//       applyData(0x01)  // 00001
//       // Cycle 2: new data triggers transition
//       applyData(0x02)  // 00010
//       // Cycle 3: new data again
//       applyData(0x04)  // 00100

//       // Not enough context to test ADD/DROP yet, so expect nothing
//       c.io.ADD.expect(false.B)
//       c.io.DROP.expect(false.B)

//       // You can now inspect internal signals or keep stepping
//       // Add more patterns here and compare against expected behavior
//     }
//   }
// }
