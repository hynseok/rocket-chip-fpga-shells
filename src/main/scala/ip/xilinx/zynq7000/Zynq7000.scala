package sifive.fpgashells.ip.xilinx.zynq7000

import chisel3._
import chisel3.experimental.Analog
import freechips.rocketchip.util.ElaborationArtefacts
import org.chipsalliance.cde.config._

class Zynq7000FIXEDIO extends Bundle {
  val ddr_vrn = Analog(1.W)
  val ddr_vrp = Analog(1.W)
  val mio = Analog(54.W)
  val ps_clk = Analog(1.W)
  val ps_porb = Analog(1.W)
  val ps_srstb = Analog(1.W)
}

class Zynq7000DDR extends Bundle {
  val addr = Analog(15.W)
  val ba = Analog(3.W)
  val cas_n = Analog(1.W)
  val ck_n = Analog(1.W)
  val ck_p = Analog(1.W)
  val cke = Analog(1.W)
  val cs_n = Analog(1.W)
  val dm = Analog(4.W)
  val dq = Analog(32.W)
  val dqs_n = Analog(4.W)
  val dqs_p = Analog(4.W)
  val odt = Analog(1.W)
  val ras_n = Analog(1.W)
  val reset_n = Analog(1.W)
  val we_n = Analog(1.W)
}

class system_wrapper(implicit val p:Parameters) extends BlackBox {
  val io = IO(new Bundle {
    val DDR = new Zynq7000DDR
    val FIXED_IO = new Zynq7000FIXEDIO
    
    val ext_clk_in = Input(Clock())
    val FCLK_CLK0 = Output(Clock())
    val FCLK_RESET0_N = Output(Bool())
    
    val UART0_TX = Output(Bool())
    val UART0_RX = Input(Bool())
    
    // M_AXI (32-bit data) - PS to PL (Rocket MMIO)
    val M_AXI_araddr = Output(UInt(32.W))
    val M_AXI_arburst = Output(UInt(2.W))
    val M_AXI_arcache = Output(UInt(4.W))
    val M_AXI_arid = Output(UInt(12.W))
    val M_AXI_arlen = Output(UInt(8.W))
    val M_AXI_arlock = Output(UInt(1.W))
    val M_AXI_arprot = Output(UInt(3.W))
    val M_AXI_arqos = Output(UInt(4.W))
    val M_AXI_arready = Input(Bool())
    val M_AXI_arsize = Output(UInt(3.W))
    val M_AXI_arvalid = Output(Bool())
    
    val M_AXI_awaddr = Output(UInt(32.W))
    val M_AXI_awburst = Output(UInt(2.W))
    val M_AXI_awcache = Output(UInt(4.W))
    val M_AXI_awid = Output(UInt(12.W))
    val M_AXI_awlen = Output(UInt(8.W))
    val M_AXI_awlock = Output(UInt(1.W))
    val M_AXI_awprot = Output(UInt(3.W))
    val M_AXI_awqos = Output(UInt(4.W))
    val M_AXI_awready = Input(Bool())
    val M_AXI_awsize = Output(UInt(3.W))
    val M_AXI_awvalid = Output(Bool())
    
    val M_AXI_bid = Input(UInt(12.W))
    val M_AXI_bready = Output(Bool())
    val M_AXI_bresp = Input(UInt(2.W))
    val M_AXI_bvalid = Input(Bool())
    
    val M_AXI_rdata = Input(UInt(32.W))
    val M_AXI_rid = Input(UInt(12.W))
    val M_AXI_rlast = Input(Bool())
    val M_AXI_rready = Output(Bool())
    val M_AXI_rresp = Input(UInt(2.W))
    val M_AXI_rvalid = Input(Bool())
    
    val M_AXI_wdata = Output(UInt(32.W))
    val M_AXI_wlast = Output(Bool())
    val M_AXI_wready = Input(Bool())
    val M_AXI_wstrb = Output(UInt(4.W))
    val M_AXI_wvalid = Output(Bool())

    // S_AXI (64-bit data) - PL (Rocket ExtMem) to PS
    val S_AXI_araddr = Input(UInt(32.W))
    val S_AXI_arburst = Input(UInt(2.W))
    val S_AXI_arcache = Input(UInt(4.W))
    val S_AXI_arid = Input(UInt(6.W))
    val S_AXI_arlen = Input(UInt(8.W))
    val S_AXI_arlock = Input(UInt(1.W))
    val S_AXI_arprot = Input(UInt(3.W))
    val S_AXI_arqos = Input(UInt(4.W))
    val S_AXI_arready = Output(Bool())
    val S_AXI_arsize = Input(UInt(3.W))
    val S_AXI_arvalid = Input(Bool())
    
    val S_AXI_awaddr = Input(UInt(32.W))
    val S_AXI_awburst = Input(UInt(2.W))
    val S_AXI_awcache = Input(UInt(4.W))
    val S_AXI_awid = Input(UInt(6.W))
    val S_AXI_awlen = Input(UInt(8.W))
    val S_AXI_awlock = Input(UInt(1.W))
    val S_AXI_awprot = Input(UInt(3.W))
    val S_AXI_awqos = Input(UInt(4.W))
    val S_AXI_awready = Output(Bool())
    val S_AXI_awsize = Input(UInt(3.W))
    val S_AXI_awvalid = Input(Bool())
    
    val S_AXI_bid = Output(UInt(6.W))
    val S_AXI_bready = Input(Bool())
    val S_AXI_bresp = Output(UInt(2.W))
    val S_AXI_bvalid = Output(Bool())
    
    val S_AXI_rdata = Output(UInt(64.W))
    val S_AXI_rid = Output(UInt(6.W))
    val S_AXI_rlast = Output(Bool())
    val S_AXI_rready = Input(Bool())
    val S_AXI_rresp = Output(UInt(2.W))
    val S_AXI_rvalid = Output(Bool())
    
    val S_AXI_wdata = Input(UInt(64.W))
    val S_AXI_wlast = Input(Bool())
    val S_AXI_wready = Output(Bool())
    val S_AXI_wstrb = Input(UInt(8.W))
    val S_AXI_wvalid = Input(Bool())
  })
}
