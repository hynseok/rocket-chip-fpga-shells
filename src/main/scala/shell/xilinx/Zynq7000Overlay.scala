package sifive.fpgashells.shell.xilinx

import chisel3._
import org.chipsalliance.cde.config._
import freechips.rocketchip.prci._
import freechips.rocketchip.diplomacy._
import freechips.rocketchip.amba.axi4._
import sifive.fpgashells.ip.xilinx.zynq7000._
import sifive.fpgashells.shell._

case class Zynq7000ShellInput()
case class Zynq7000DesignInput()(implicit val p: Parameters)
case class Zynq7000OverlayOutput(
  pl2ps: AXI4SlaveNode,
  ps_clkNode: ClockSourceNode,
  uartNode: BundleBridgeSource[sifive.blocks.devices.uart.UARTPortIO]
)

trait Zynq7000ShellPlacer[Shell] extends ShellPlacer[Zynq7000DesignInput, Zynq7000ShellInput, Zynq7000OverlayOutput]

case object Zynq7000OverlayKey extends Field[Seq[DesignPlacer[Zynq7000DesignInput, Zynq7000ShellInput, Zynq7000OverlayOutput]]](Nil)

class Zynq7000DesignShellPlacer(val shell: sifive.fpgashells.shell.xilinx.ZedboardShellBasicOverlays, val shellInput: Zynq7000ShellInput)(implicit val valName: ValName) extends Zynq7000ShellPlacer[sifive.fpgashells.shell.xilinx.ZedboardShellBasicOverlays] {
  def place(designInput: Zynq7000DesignInput) = new Zynq7000PlacedOverlay(shell, valName.name, designInput, shellInput)
}

class Zynq7000PlacedOverlay(val shell: sifive.fpgashells.shell.xilinx.ZedboardShellBasicOverlays, val name: String, val designInput: Zynq7000DesignInput, val shellInput: Zynq7000ShellInput)
  extends PlacedOverlay[Zynq7000DesignInput, Zynq7000ShellInput, Zynq7000OverlayOutput] {
  implicit val p = designInput.p

  val pl2psNode = AXI4SlaveNode(Seq(AXI4SlavePortParameters(
    slaves = Seq(AXI4SlaveParameters(
      address       = Seq(AddressSet(0x0, 0x1FFFFFFF)), // 512MB RAM
      executable    = true,
      supportsWrite = TransferSizes(1, 64),
      supportsRead  = TransferSizes(1, 64),
      interleavedId = Some(0)
    )),
    beatBytes = 8 // 64-bit data bus
  )))
  
  val ps_clkNode = ClockSourceNode(Seq(ClockSourceParameters(give = Some(ClockParameters(freqMHz = 50)))))
  val uartNode = BundleBridgeSource(() => new sifive.blocks.devices.uart.UARTPortIO(sifive.blocks.devices.uart.UARTParams(0)))

  def overlayOutput = Zynq7000OverlayOutput(
    pl2ps = pl2psNode,
    ps_clkNode = ps_clkNode,
    uartNode = uartNode
  )

  val io = InModuleBody {
    implicit val p: Parameters = designInput.p
    val zynq = Module(new system_wrapper)
    
    // M_AXI is disabled/disconnected, tie off inputs
    zynq.io.M_AXI_awready := false.B
    zynq.io.M_AXI_arready := false.B
    zynq.io.M_AXI_wready := false.B
    zynq.io.M_AXI_bvalid := false.B
    zynq.io.M_AXI_bresp := 0.U
    zynq.io.M_AXI_bid := 0.U
    zynq.io.M_AXI_rvalid := false.B
    zynq.io.M_AXI_rdata := 0.U
    zynq.io.M_AXI_rresp := 0.U
    zynq.io.M_AXI_rlast := false.B
    zynq.io.M_AXI_rid := 0.U
    zynq.io.ext_clk_in := zynq.io.FCLK_CLK0

    // Bind AXI Slave (PL to PS)
    val (pl2ps_axi, _) = pl2psNode.in(0)
    zynq.io.S_AXI_awvalid := pl2ps_axi.aw.valid
    pl2ps_axi.aw.ready := zynq.io.S_AXI_awready
    zynq.io.S_AXI_awaddr := pl2ps_axi.aw.bits.addr
    zynq.io.S_AXI_awid := pl2ps_axi.aw.bits.id
    zynq.io.S_AXI_awlen := pl2ps_axi.aw.bits.len
    zynq.io.S_AXI_awsize := pl2ps_axi.aw.bits.size
    zynq.io.S_AXI_awburst := pl2ps_axi.aw.bits.burst
    zynq.io.S_AXI_awlock := pl2ps_axi.aw.bits.lock
    zynq.io.S_AXI_awcache := pl2ps_axi.aw.bits.cache
    zynq.io.S_AXI_awprot := pl2ps_axi.aw.bits.prot
    zynq.io.S_AXI_awqos := pl2ps_axi.aw.bits.qos

    zynq.io.S_AXI_arvalid := pl2ps_axi.ar.valid
    pl2ps_axi.ar.ready := zynq.io.S_AXI_arready
    zynq.io.S_AXI_araddr := pl2ps_axi.ar.bits.addr
    zynq.io.S_AXI_arid := pl2ps_axi.ar.bits.id
    zynq.io.S_AXI_arlen := pl2ps_axi.ar.bits.len
    zynq.io.S_AXI_arsize := pl2ps_axi.ar.bits.size
    zynq.io.S_AXI_arburst := pl2ps_axi.ar.bits.burst
    zynq.io.S_AXI_arlock := pl2ps_axi.ar.bits.lock
    zynq.io.S_AXI_arcache := pl2ps_axi.ar.bits.cache
    zynq.io.S_AXI_arprot := pl2ps_axi.ar.bits.prot
    zynq.io.S_AXI_arqos := pl2ps_axi.ar.bits.qos

    zynq.io.S_AXI_wvalid := pl2ps_axi.w.valid
    pl2ps_axi.w.ready := zynq.io.S_AXI_wready
    zynq.io.S_AXI_wdata := pl2ps_axi.w.bits.data
    zynq.io.S_AXI_wstrb := pl2ps_axi.w.bits.strb
    zynq.io.S_AXI_wlast := pl2ps_axi.w.bits.last

    pl2ps_axi.b.valid := zynq.io.S_AXI_bvalid
    zynq.io.S_AXI_bready := pl2ps_axi.b.ready
    pl2ps_axi.b.bits.resp := zynq.io.S_AXI_bresp
    pl2ps_axi.b.bits.id := zynq.io.S_AXI_bid

    pl2ps_axi.r.valid := zynq.io.S_AXI_rvalid
    zynq.io.S_AXI_rready := pl2ps_axi.r.ready
    pl2ps_axi.r.bits.data := zynq.io.S_AXI_rdata
    pl2ps_axi.r.bits.resp := zynq.io.S_AXI_rresp
    pl2ps_axi.r.bits.id := zynq.io.S_AXI_rid
    pl2ps_axi.r.bits.last := zynq.io.S_AXI_rlast

    // Provide clock to block design wrapper if it requires ext_clk_in
    // We'll feed it the shell sys_clock just in case it needs it
    // zynq.io.ext_clk_in := shell.sys_clock.get.get.overlayOutput.node.out(0)._1.clock

    val (clk_out, _) = ps_clkNode.out(0)
    
    clk_out.clock := zynq.io.FCLK_CLK0
    clk_out.reset := !zynq.io.FCLK_RESET0_N

    // Output the BlackBox to the module level
    val bbundle = Wire(new Bundle {
      val DDR = new Zynq7000DDR
      val FIXED_IO = new Zynq7000FIXEDIO
      val FCLK_CLK0 = Output(Clock())
      val FCLK_RESET0_N = Output(Bool())
      val UART0_TX = Output(Bool())
      val UART0_RX = Input(Bool())
    })
    
    bbundle.DDR <> zynq.io.DDR
    bbundle.FIXED_IO <> zynq.io.FIXED_IO
    bbundle.FCLK_CLK0 := zynq.io.FCLK_CLK0
    bbundle.FCLK_RESET0_N := zynq.io.FCLK_RESET0_N
    bbundle.UART0_TX := zynq.io.UART0_TX
    zynq.io.UART0_RX := bbundle.UART0_RX
    
    // Connect BundleBridge to Zynq UART0
    val uart_wire = uartNode.bundle
    // Zynq's TX goes to Rocket's RX (via txd)
    uart_wire.txd := bbundle.UART0_TX
    // Rocket's TX (via rxd) goes to Zynq's RX
    bbundle.UART0_RX := uart_wire.rxd
    
    bbundle
  }
}
