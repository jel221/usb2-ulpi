module DLatch (
    input  d,
    input  en,
    output reg q 
);

always @(en, d)
    if (en)
        q = d;

endmodule