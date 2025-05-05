package utm

import chisel3._
import chisel3.util._

class USBInterruptControlIO extends Bundle {
  val clk = Input(Clock())
  val rst = Input(Reset())
  val interrupt = Output(Bool())

  val host_disconnect = Input(Bool())
  val vbus_valid      = Input(Bool())
  val sess_valid      = Input(Bool())
  val sess_end        = Input(Bool())
  val ld_dig          = Input(Bool())

  /* Rise */
  val host_disconnect_rise  = Input(Bool())
  val vbus_valid_rise       = Input(Bool())
  val sess_valid_rise       = Input(Bool())
  val sess_end_rise         = Input(Bool())
  val ld_dig_rise           = Input(Bool())

  /* Fall */
  val host_disconnect_fall  = Input(Bool())
  val vbus_valid_fall       = Input(Bool())
  val sess_valid_fall       = Input(Bool())
  val sess_end_fall         = Input(Bool())
  val ld_dig_fall           = Input(Bool())

  /* Interrupt outputs. */
  val host_disconnect_rise_intr = Output(Bool())
  val vbus_valid_rise_intr      = Output(Bool())
  val sess_valid_rise_intr      = Output(Bool())
  val sess_end_rise_intr        = Output(Bool())
  val ld_dig_rise_intr          = Output(Bool())

  val host_disconnect_fall_intr = Output(Bool())
  val vbus_valid_fall_intr      = Output(Bool())
  val sess_valid_fall_intr      = Output(Bool())
  val sess_end_fall_intr        = Output(Bool())
  val ld_dig_fall_intr          = Output(Bool())   
}

class USBInterruptControl() extends Module {

  val io = IO(new USBInterruptControlIO)
  
  def risingEdge(x: Bool) = x && !RegNext(x)
  def fallingEdge(x: Bool) = !x && RegNext(x)

  val host_disconnect_rise_intr = risingEdge(io.host_disconnect) && io.host_disconnect_rise
  val vbus_valid_rise_intr      = risingEdge(io.vbus_valid)      && io.vbus_valid_rise
  val sess_valid_rise_intr      = risingEdge(io.sess_valid)      && io.sess_valid_rise
  val sess_end_rise_intr        = risingEdge(io.sess_end)        && io.sess_end_rise  
  val ld_dig_rise_intr          = risingEdge(io.ld_dig)          && io.ld_dig_rise    

  val host_disconnect_fall_intr = fallingEdge(io.host_disconnect) && io.host_disconnect_fall
  val vbus_valid_fall_intr      = fallingEdge(io.vbus_valid)      && io.vbus_valid_fall
  val sess_valid_fall_intr      = fallingEdge(io.sess_valid)      && io.sess_valid_fall
  val sess_end_fall_intr        = fallingEdge(io.sess_end)        && io.sess_end_fall
  val ld_dig_fall_intr          = fallingEdge(io.ld_dig)          && io.ld_dig_fall
  
  io.host_disconnect_rise_intr :=  host_disconnect_rise_intr
  io.vbus_valid_rise_intr      :=  vbus_valid_rise_intr     
  io.sess_valid_rise_intr      :=  sess_valid_rise_intr     
  io.sess_end_rise_intr        :=  sess_end_rise_intr       
  io.ld_dig_rise_intr          :=  ld_dig_rise_intr         

  io.host_disconnect_fall_intr := host_disconnect_fall_intr 
  io.vbus_valid_fall_intr      := vbus_valid_fall_intr      
  io.sess_valid_fall_intr      := sess_valid_fall_intr      
  io.sess_end_fall_intr        := sess_end_fall_intr        
  io.ld_dig_fall_intr          := ld_dig_fall_intr          

  val and_all = Seq(
    host_disconnect_rise_intr, host_disconnect_fall_intr,
    vbus_valid_rise_intr, vbus_valid_fall_intr,
    sess_valid_rise_intr, sess_valid_fall_intr,
    sess_end_rise_intr, sess_end_fall_intr,
    ld_dig_rise_intr, ld_dig_fall_intr
    ).reduce(_ && _)

  io.interrupt := and_all
}