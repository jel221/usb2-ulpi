#include "mmio.h"

#define UTMI_TEST_DATA0 0x1234
#define UTMI_TEST_DATA1 0x1234
#define UTMI_TEST_DONE 0x1234
#define UTMI_TEST_FAIL 0x1234
#define UTMI_TEST_EX 0x1234

int main(void){
    // WARNING: RIGHT NOW IT IS JUST THE SRAM_BIST CODE
    reg_write32(UTMI_TEST_DATA0, 0);
    reg_write32(UTMI_TEST_DATA1, 0xffffffff);

    reg_write8(UTMI_TEST_EX, 1);

    // wait for peripheral to complete
    while ((reg_read8(UTMI_TEST_DONE) & 0x1) == 0) ;

    if ((reg_read8(UTMI_TEST_FAIL) & 0x1) == 0) {
        printf("UTMI TEST succeeded!\n");
    } else {
        printf("UTMI TEST failed!\n");
    }

    reg_write32(UTMI_TEST_DATA0, 0xcafef00d);
    reg_write32(UTMI_TEST_DATA1, 0xdeadbeef);

    reg_write8(UTMI_TEST_EX, 1);

    // wait for peripheral to complete
    while ((reg_read8(UTMI_TEST_DONE) & 0x1) == 0) ;

    if ((reg_read8(UTMI_TEST_FAIL) & 0x1) == 0) {
        printf("UTMI TEST succeeded!\n");
    } else {
        printf("UTMI TEST failed!\n");
    }

    reg_write32(UTMI_TEST_DATA0, 0xdeadbeef);
    reg_write32(UTMI_TEST_DATA1, 0xf00dd00d);

    reg_write8(UTMI_TEST_EX, 1);

    // wait for peripheral to complete
    while ((reg_read8(UTMI_TEST_DONE) & 0x1) == 0) ;

    if ((reg_read8(UTMI_TEST_FAIL) & 0x1) == 0) {
        printf("UTMI TEST succeeded!\n");
    } else {
        printf("UTMI TEST failed!\n");
    }

    return 0;
}
