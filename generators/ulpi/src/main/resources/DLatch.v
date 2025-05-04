module DLatch (
    input  d,
    input  en,
    input  rst,
    output reg q 
);

always @(en, d)
    if (en)
        q = d;

endmodule