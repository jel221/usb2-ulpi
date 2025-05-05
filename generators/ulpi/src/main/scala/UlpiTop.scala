package utm

import chisel3._
import chisel3.util._
import chisel3.experimental.Analog

class UlpiIO(dataWidth: Int) extends Bundle {
    val clk = Output(Clock()) // This is the interface clock.
    val rst = Input(Bool())
    
    val dir = Output(Bool())
    val stp = Input(Bool())
    val nxt = Output(Bool())

    /* Need a blackbox to have Verilog's inout for the bidirectional bus.
       You can have Analog types in Chisel, but you can only connect them with other Analog types. */
    val data = Analog(dataWidth.W)
}

class UlpiTop(dataWidth: Int)
    extends Module {

  val ulpi_phy = Module(new UlpiPHY(dataWidth))

  val bus_module = Module(new TristateBusBlackBox(dataWidth))
  bus_module.io.oe := ulpi_phy.io.oe
  bus_module.io.data_out := ulpi_phy.io.data_out
  ulpi_phy.io.data_in := bus_module.io.data_in
  
  val io = IO(new UlpiIO(dataWidth))
  io.clk := ulpi_phy.io.clk
  ulpi_phy.io.rst := io.rst
  io.data <> bus_module.io.bus
  io.dir := ulpi_phy.io.dir
  ulpi_phy.io.stp := io.stp
  io.nxt := ulpi_phy.io.nxt
}