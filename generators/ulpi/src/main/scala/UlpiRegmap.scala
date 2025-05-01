package utm

import chisel3._
import chisel3.util._
import chisel3.util.{switch, is}

class UlpiRegmapIO extends Bundle {
    val clk = Input(Clock()) // 60 MHz
    val rst = Input(Reset())

    val en_r = Input(Bool()) // Read
    val en_w = Input(Bool()) // Write (write, set, clear)
    val addr = Input(UInt(16.W))
    val dataIn = Input(UInt(8.W))
    val dataOut = Output(UInt(8.W))
}

class UlpiRegmap()
    extends Module {

  val io = IO(new UlpiRegmapIO)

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
  val vendor_id_low       = RegInit(0.U(8.W))
  val vendor_id_high      = RegInit(0.U(8.W))
  val product_id_low      = RegInit(0.U(8.W))
  val product_id_high     = RegInit(0.U(8.W))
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
  
  when(io.en_r) {
    switch(io.addr) {
      is(Address.VendorIDLow)   { io.dataOut := vendor_id_low   }
      is(Address.VendorIDHigh)  { io.dataOut := vendor_id_high  }
      is(Address.ProductIDLow)  { io.dataOut := product_id_low  }
      is(Address.ProductIDHigh) { io.dataOut := product_id_high }
      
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
      is(Address.VendorIDLow)       { vendor_id_low := io.dataIn }
      is(Address.VendorIDHigh)      { vendor_id_high := io.dataIn }
      is(Address.ProductIDLow)      { product_id_low := io.dataIn }
      is(Address.ProductIDHigh)     { product_id_high := io.dataIn }
      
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
  }
}
