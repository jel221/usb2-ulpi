package tx

import chisel3._
import chisel3.util._

class TxBlackBox(dataWidth: Int) extends BlackBox with HasBlackBoxResource {
    require(dataWidth == 8 || dataWidth == 16, "TX data width must be 8 or 16 bits")\
    
    val io = IO(new Bundle {
        val clk = Input(Clock())
        
        val tx_valid = Input(Bool())
        val tx_ready = Output(Bool())
        val tx_data  = Input(UInt(dataWidth.W))

        val rpu = Output(Bool())

        val vpo = Output(Bool())
        val vno = Output(Bool())
        val oeb = Output(Bool())

        val hs_data     = Output(Bool())
        val hs_drive_en = Output(Bool())
        val hs_cs_en    = Output(Bool())
    })

}
