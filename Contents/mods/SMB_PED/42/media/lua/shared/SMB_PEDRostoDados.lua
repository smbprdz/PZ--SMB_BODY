--        __     __
-- _|_   (_ ||\/|__) /\ _ _ _ _|   _
--  |    __)||  |__)/--|_| (_(_||_|/_
--                     |

SMB_PED_ROSTO_TOTAL = 44 -- Quantos estados o laboratorio tem; o indice vai de 0 ao total menos 1.
SMB_PED_ROSTO_PECAS = 21 -- Quantas pecas de expressao existem por tom de pele.
SMB_PED_ROSTO_TONS = 5 -- Quantos tons de pele tem textura de expressao.
SMB_PED_ROSTO_ESTADOS = 21 -- Os primeiros indices sao os estados; os seguintes, os quadros das falas.
SMB_PED_ROSTO_NOMES = {"neutro", "atento", "desconfiado", "bravo leve", "bravo", "furioso (grito)", "assustado leve", "assustado", "com dor", "com nojo", "triste", "cansado", "exausto", "sorriso fechado", "sorriso com dente", "riso", "deboche", "surpresa", "concentrado (mirando)", "SIMBA: olhar de quem manda", "SIMBA: meio sorriso", "falar bravo 00 (S)", "falar bravo 01 (A)", "falar bravo 02 (I)", "falar bravo 03 (D)", "falar bravo 04 (A)", "falar bravo 05 (QU)", "falar bravo 06 (I!)", "falar sorrindo 00 (QU)", "falar sorrindo 01 (E)", "falar sorrindo 02 (B)", "falar sorrindo 03 (OM)", "falar sorrindo 04 (T)", "falar sorrindo 05 (E)", "falar sorrindo 06 (V)", "falar sorrindo 07 (ER)", "falar com medo 00 (F)", "falar com medo 01 (E)", "falar com medo 02 (CH)", "falar com medo 03 (A)", "falar com medo 04 (P)", "falar com medo 05 (O)", "falar com medo 06 (RT)", "falar com medo 07 (A!)"} -- Nome de cada indice, a partir do indice 0.
SMB_PED_ROSTO_EXPRESSAO = {0, 1, 2, 3, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12, 12, 13, 14, 15, 16, 17, 18, 3, 3, 3, 3, 3, 3, 3, 12, 12, 12, 12, 19, 12, 12, 12, 20, 20, 20, 20, 20, 20, 20, 20} -- Escolha de textura da peca da expressao, por indice; o item e o do tom de pele do jogador.
SMB_PED_ROSTO_OLHAR = {0, 0, 1, 0, 0, 0, 2, 2, 0, 3, 3, 3, 0, 0, 0, 0, 4, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 5, 5, 5, 0, 0, 0} -- Olhar de cada indice; a escolha de textura da iris e cor vezes olhares mais este numero.
SMB_PED_ROSTO_OLHARES = 6 -- Quantas texturas de olhar existem por cor de iris.
SMB_PED_ROSTO_CORES = 7 -- Quantas cores de iris existem; a cor vai de 0 ao total menos 1.
SMB_PED_ROSTO_COR_PADRAO = 1 -- Cor de iris de quem ainda nao escolheu.
SMB_PED_ROSTO_COR_NOMES = {"castanho escuro", "castanho", "mel", "avela", "verde", "azul", "cinza"} -- Nome de cada cor de iris, a partir da cor 0.
SMB_PED_ROSTO_BRANCO_NOMES = {"limpo", "amarelado", "avermelhado leve", "avermelhado forte"} -- Nome de cada variacao do branco do olho, a partir da 0.
SMB_PED_ROSTO_TINTAS = {{{1.0000, 1.0000, 1.0000}, {1.0000, 0.9500, 0.8200}, {1.0000, 0.9000, 0.8800}, {1.0000, 0.8300, 0.8100}}, {{1.0000, 1.0000, 1.0000}, {1.0000, 0.9500, 0.8200}, {1.0000, 0.9000, 0.8800}, {1.0000, 0.8300, 0.8100}}, {{1.0000, 1.0000, 1.0000}, {1.0000, 0.9500, 0.8200}, {1.0000, 0.9000, 0.8800}, {1.0000, 0.8300, 0.8100}}, {{0.6909, 0.6823, 0.6695}, {0.6909, 0.6482, 0.5490}, {0.6909, 0.6141, 0.5892}, {0.6909, 0.5663, 0.5423}}, {{0.5419, 0.5320, 0.5171}, {0.5419, 0.5054, 0.4240}, {0.5419, 0.4788, 0.4550}, {0.5419, 0.4416, 0.4188}}} -- Tinta do branco do olho por tom de pele e por variacao, de 0 a 1.
SMB_PED_ROSTO_FALAS = {{21, 7}, {28, 8}, {36, 8}} -- Primeiro indice e numero de quadros de cada fala.
