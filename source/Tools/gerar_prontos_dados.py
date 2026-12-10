#!/usr/bin/env python3
"""Gera PedRoupaProntosDados.java a partir de dados/prontos.bin, igual a PedRoupaProntos.fonteJava (base64 url com preenchimento, partes de 65532 caracteres, LF)."""
import base64
import sys

PARTE = 65532


def fonte_java(classe, versao, pacote):
    b64 = base64.urlsafe_b64encode(pacote).decode("ascii")
    partes = [b64[o:o + PARTE] for o in range(0, len(b64), PARTE)]
    s = "package com.simbaproduz.ped.runtime;\n\nfinal class %s {\n" % classe
    s += '    static final String VERSAO = "%s";\n' % versao
    s += "    static final int TAMANHO = %d;\n" % len(pacote)
    s += "    private static final String[] PARTES = {\n"
    s += ",\n".join('            "%s"' % p for p in partes) + "\n"
    s += "    };\n\n    private %s() {\n    }\n\n" % classe
    s += "    static byte[] bytes() {\n        return PedRoupaProntos.base64(PARTES, TAMANHO);\n    }\n\n"
    s += "    static String[] partes() {\n        return PARTES.clone();\n    }\n}\n"
    return s


if __name__ == "__main__":
    entrada, saida, versao = sys.argv[1:4]
    with open(entrada, "rb") as f:
        dados = f.read()
    with open(saida, "w", encoding="utf-8", newline="") as f:
        f.write(fonte_java("PedRoupaProntosDados", versao, dados))
