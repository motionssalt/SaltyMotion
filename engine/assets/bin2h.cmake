file(READ ${IN} hex HEX)
string(REGEX REPLACE "([0-9a-f][0-9a-f])" "0x\\1," bytes ${hex})
file(WRITE ${OUT} "static const unsigned char kFontData[] = {${bytes}};\n")
