module ClockGate (
    input  clk,    
    input  enable,
    output gclk
);
    reg en_latch;

    always_latch 
      if (~clk)
        en_latch <= enable;

    assign g_clk = clk & en_latch;
endmodule