package utm

import chisel3._
import chisel3.util._
import chisel3.util.{switch, is}

class UlpiRegmapIO extends Bundle {
    val clk = Input(Clock()) // 60 MHz
    val rst = Input(Reset())
    val rst_suspend = Input(Bool())

    val en_r = Input(Bool()) // Read
    val en_w = Input(Bool()) // Write (write, set, clear)
    val addr = Input(UInt(16.W))
    val dataIn = Input(UInt(8.W))
    val dataOut = Output(UInt(8.W))
}

class UlpiRegmapInfo extends Bundle {
  val xcvr_select  = Output(UInt(2.W))
  val term_select  = Output(Bool())
  val op_mode      = Output(UInt(2.W))
  val utm_reset    = Output(Reset())
  val suspend_m    = Output(Bool())
  val ld_pullup    = Output(Bool())
  val dp_pulldown  = Output(Bool())
  val dm_pulldown  = Output(Bool())
  val dischrg_vbus = Output(Bool())
  val chrg_vbus    = Output(Bool())
  val drv_vbus     = Output(Bool())
  val drv_vbus_external = Output(Bool())
  // UseExternalVbusIndicator is optional.
  /* Rise */
  val host_disconnect_rise = Output(Bool())
  val vbus_valid_rise      = Output(Bool())
  val sess_valid_rise      = Output(Bool())
  val sess_end_rise        = Output(Bool())
  val ld_gnd_rise          = Output(Bool())

  /* Fall */
  val host_disconnect_fall = Output(Bool())
  val vbus_valid_fall      = Output(Bool())
  val sess_valid_fall      = Output(Bool())
  val sess_end_fall        = Output(Bool()) 
  val ld_gnd_fall          = Output(Bool())

  /* Regular thing */
  val host_disconnect      = Output(Bool())
  val vbus_valid           = Output(Bool())
  val sess_valid           = Output(Bool())
  val sess_end             = Output(Bool())
  val ld_gnd               = Output(Bool())
}

class UlpiRegmap(vendorID: Int, productID: Int)
    extends Module {

  val io = IO(new UlpiRegmapIO)
  val info = IO(new UlpiRegmapInfo)

  object Address {
    val VendorIDLow       = 0x00.U(16.W)
    val VendorIDHigh      = 0x01.U(16.W)
    val ProductIDLow      = 0x02.U(16.W)
    val ProductIDHigh     = 0x03.U(16.W)
    val FunctionControl   = Seq(0x04.U(16.W), 0x05.U(16.W), 0x06.U(16.W))
    val InterfaceControl  = Seq(0x07.U(16.W), 0x08.U(16.W), 0x09.U(16.W))
    val OTGControl        = Seq(0x0A.U(16.W), 0x0B.U(16.W), 0x0C.U(16.W))
    val USBIntEnRising    = Seq(0x0D.U(16.W), 0x0E.U(16.W), 0x0F.U(16.W))
    val USBIntEnFalling   = Seq(0x10.U(16.W), 0x11.U(16.W), 0x12.U(16.W))
    val USBIntStatus      = 0x13.U(16.W)
    val USBIntLatch       = 0x14.U(16.W)
    val Debug             = 0x15.U(16.W)
    val ScratchRegister   = Seq(0x16.U(16.W), 0x17.U(16.W), 0x18.U(16.W))
  }

  /* Register declarations START */
  val vendor_id           = RegInit(vendorID.U(16.W))
  val product_id          = RegInit(productID.U(16.W))
  val function            = RegInit(0x41.U(8.W)) //01000001
  val interface           = RegInit(0x3.U(8.W)) // 0110
  val otg                 = RegInit(0.U(8.W))
  val intr_enable_rising  = RegInit(0x1F.U(8.W))
  val intr_enable_falling = RegInit(0x1F.U(8.W))
  val intr_status         = RegInit(0.U(8.W))
  val intr_latch          = RegInit(0.U(8.W))
  val debug               = RegInit(0.U(8.W))
  val scratch             = RegInit(0.U(8.W))
  val reserved            = RegInit(0.U(8.W))
  val vendor              = RegInit(0.U(8.W))
  val scratch_extended    = RegInit(0.U(8.W))

  info.xcvr_select  := function(1, 0)
  info.term_select  := function(2)
  info.op_mode      := function(4, 3)
  info.utm_reset    := function(5)
  info.suspend_m    := function(6)

  info.ld_pullup    := otg(0)
  info.dp_pulldown  := otg(1)
  info.dm_pulldown  := otg(2)
  info.dischrg_vbus := otg(3)
  info.chrg_vbus    := otg(4)
  info.drv_vbus     := otg(5)
  info.drv_vbus_external := otg(6)
  // ExternalVbusIndicator is optional.

  info.host_disconnect_rise := intr_enable_rising(0)
  info.vbus_valid_rise      := intr_enable_rising(1)
  info.sess_valid_rise      := intr_enable_rising(2)
  info.sess_end_rise        := intr_enable_rising(3)
  info.ld_gnd_rise          := intr_enable_rising(4)

  info.host_disconnect_fall := intr_enable_falling(0)
  info.vbus_valid_fall      := intr_enable_falling(1)
  info.sess_valid_fall      := intr_enable_falling(2)
  info.sess_end_fall        := intr_enable_falling(3) 
  info.ld_gnd_fall          := intr_enable_falling(4)

  info.host_disconnect      := intr_status(0)
  info.vbus_valid           := intr_status(1)
  info.sess_valid           := intr_status(2)
  info.sess_end             := intr_status(3)
  info.ld_gnd               := intr_status(4)   
  
  when(io.en_r) {
    switch(io.addr) {
      is(Address.VendorIDLow)   { io.dataOut := vendor_id(7, 0)   }
      is(Address.VendorIDHigh)  { io.dataOut := vendor_id(15, 8)  }
      is(Address.ProductIDLow)  { io.dataOut := product_id(7, 0)  }
      is(Address.ProductIDHigh) { io.dataOut := product_id(15, 8) }
      
      // Function Control registers
      is(Address.FunctionControl(0)) { io.dataOut := function }
      is(Address.FunctionControl(1)) { io.dataOut := function }
      is(Address.FunctionControl(2)) { io.dataOut := function }
      
      // Interface Control registers
      is(Address.InterfaceControl(0)) { io.dataOut := interface }
      is(Address.InterfaceControl(1)) { io.dataOut := interface }
      is(Address.InterfaceControl(2)) { io.dataOut := interface }
      
      // OTG Control registers
      is(Address.OTGControl(0)) { io.dataOut := otg }
      is(Address.OTGControl(1)) { io.dataOut := otg }
      is(Address.OTGControl(2)) { io.dataOut := otg }
      
      // USB Interrupt Enable Rising registers
      is(Address.USBIntEnRising(0)) { io.dataOut := intr_enable_rising }
      is(Address.USBIntEnRising(1)) { io.dataOut := intr_enable_rising }
      is(Address.USBIntEnRising(2)) { io.dataOut := intr_enable_rising }
      
      // USB Interrupt Enable Falling registers
      is(Address.USBIntEnFalling(0)) { io.dataOut := intr_enable_falling }
      is(Address.USBIntEnFalling(1)) { io.dataOut := intr_enable_falling }
      is(Address.USBIntEnFalling(2)) { io.dataOut := intr_enable_falling }
      
      is(Address.USBIntStatus) { io.dataOut := intr_status }
      is(Address.USBIntLatch)  { io.dataOut := intr_latch }
      is(Address.Debug)        { io.dataOut := debug }
      
      // Scratch registers
      is(Address.ScratchRegister(0)) { io.dataOut := scratch }
      is(Address.ScratchRegister(1)) { io.dataOut := scratch }
      is(Address.ScratchRegister(2)) { io.dataOut := scratch }
    }
  }
  .elsewhen(io.en_w) {
    switch(io.addr) {
      // Function Control registers
      is(Address.FunctionControl(0)) { function := io.dataIn }
      is(Address.FunctionControl(1)) { function := function | io.dataIn }
      is(Address.FunctionControl(2)) { function := 0x41.U }
      
      // Interface Control registers
      is(Address.InterfaceControl(0)) { interface := io.dataIn }
      is(Address.InterfaceControl(1)) { interface := interface | io.dataIn }
      is(Address.InterfaceControl(2)) { interface := 0x3.U }
      
      // OTG Control registers
      is(Address.OTGControl(0)) { otg := io.dataIn }
      is(Address.OTGControl(1)) { otg := otg | io.dataIn }
      is(Address.OTGControl(2)) { otg := 0.U }
      
      // USB Interrupt Enable Rising registers
      is(Address.USBIntEnRising(0)) { intr_enable_rising := io.dataIn }
      is(Address.USBIntEnRising(1)) { intr_enable_rising := io.dataIn }
      is(Address.USBIntEnRising(2)) { intr_enable_rising := 0x1F.U }
      
      // USB Interrupt Enable Falling registers
      is(Address.USBIntEnFalling(0)) { intr_enable_falling := io.dataIn }
      is(Address.USBIntEnFalling(1)) { intr_enable_falling := intr_enable_falling | io.dataIn }
      is(Address.USBIntEnFalling(2)) { intr_enable_falling := 0x1F.U }
      
      // Scratch registers
      is(Address.ScratchRegister(0)) { scratch := io.dataIn }
      is(Address.ScratchRegister(1)) { scratch := scratch | io.dataIn }
      is(Address.ScratchRegister(2)) { scratch := 0.U }
    }
  }.elsewhen(io.rst_suspend) {
    function(6) := true.B
  }
}
