--        __     __
-- _|_   (_ ||\/|__) /\ _ _ _ _|   _
--  |    __)||  |__)/--|_| (_(_||_|/_
--                     |

SMB_PED_CRIACAO = { -- Contrato da tela de criacao do SMB PED: escolhas, ficha do servidor e marcador no HumanVisual.
    versao = 1,
    modulo = "SMB_PED",
    tabela = "SMB_PED_Fichas",
    campoPreset = "smbped",
    corpos = {"smb", "vanilla", "tomb"},
    modTomb = "TombBody",
    alturaDegraus = 9,
    alturaPadrao = 5,
    alturaPrimeiroByte = 188,
    alturaPassoByte = 3,
    alturaByteUnidade = 200,
    alturaBase = {homem = 1.78, mulher = 1.65},
    niveisForma = 3,
    formaPadrao = 1,
    bustoGluteoNaTela = false,
    niveisPelos = 4,
    pelosPadrao = 1,
    niveisVitiligo = 3,
    vitiligoPadrao = 0,
    coresOlho = {
        {nome = "CastanhoEscuro", r = 0.267, g = 0.157, b = 0.059},
        {nome = "Castanho", r = 0.416, g = 0.259, b = 0.122},
        {nome = "Mel", r = 0.58, g = 0.392, b = 0.165},
        {nome = "Avela", r = 0.471, g = 0.408, b = 0.188},
        {nome = "Verde", r = 0.337, g = 0.42, b = 0.212},
        {nome = "Azul", r = 0.29, g = 0.416, b = 0.51},
        {nome = "Cinza", r = 0.404, g = 0.451, b = 0.478},
    },
    olhoPadrao = 2,
    niveisBranco = 2,
    brancoPadrao = 0,
    olhos = {homem = {branco = "Base.SMB_PED_Branco", olhar = "Base.SMB_PED_Olhar"}, mulher = {branco = "Base.SMB_PED_KateBranco", olhar = "Base.SMB_PED_KateOlhar"}},
    olhares = 6,
    multAmarelado = {r = 1.0, g = 0.95, b = 0.82},
    tintaBranco = {
        homem = {{1.0, 1.0, 1.0}, {1.0, 1.0, 1.0}, {1.0, 1.0, 1.0}, {0.6909, 0.6823, 0.6695}, {0.5419, 0.532, 0.5171}},
        mulher = {{1.0, 1.0, 1.0}, {1.0, 1.0, 1.0}, {0.9891, 0.9887, 0.988}, {0.6951, 0.6866, 0.6739}, {0.537, 0.5271, 0.5121}},
    },
    marcador = "Base.SMB_PED_Marcador",
    pelos = {homem = "Base.SMB_PED_PelosHomem", mulher = "Base.SMB_PED_PelosMulher"},
    vitiligo = {homem = "Base.SMB_PED_VitiligoHomem", mulher = "Base.SMB_PED_VitiligoMulher"},
    tons = 5,
    lumPele = {homem = {0.8793, 0.7896, 0.6642, 0.3883, 0.2627}, mulher = {0.9059, 0.818, 0.6712, 0.3996, 0.2676}},
    tetoPelo = 0.68,
    chanceVitiligo = 20,
    chanceAmarelado = 8,
    corCabeloPadrao = {r = 0.36, g = 0.23, b = 0.14},
}

local SMB_PED_CRIACAO_TIPOS = nil -- Conjunto dos tipos de item do PED na criacao, montado na primeira consulta.

function smbPedCriacaoSexo(feminino)
    if feminino then return "mulher" end
    return "homem"
end

function smbPedCriacaoInteiro(valor, minimo, maximo)
    if type(valor) ~= "number" or valor ~= math.floor(valor) then return nil end
    if valor < minimo or valor > maximo then return nil end
    return valor
end

function smbPedCriacaoCorpoSmbAtivo()
    local funcao = nil
    if type(smbPedCorpoSmbAtivo) == "function" then
        funcao = smbPedCorpoSmbAtivo
    elseif type(smbPedLigado) == "function" then
        funcao = smbPedLigado
    end
    if funcao == nil then return false end
    local chamou, ativo = pcall(funcao)
    return chamou and ativo == true
end

function smbPedCriacaoContemMod(lista, id)
    return lista:contains(id)
end

function smbPedCriacaoTombAtivo()
    if type(getActivatedMods) ~= "function" then return false end
    local leu, lista = pcall(getActivatedMods)
    if not leu or lista == nil then return false end
    local chamou, contem = pcall(smbPedCriacaoContemMod, lista, SMB_PED_CRIACAO.modTomb)
    return chamou and contem == true
end

function smbPedCriacaoCorpoBase()
    if smbPedCriacaoTombAtivo() then return 2 end
    return 1
end

function smbPedCriacaoCorposDaLista()
    if smbPedCriacaoCorpoSmbAtivo() then return {0} end
    return {smbPedCriacaoCorpoBase()}
end

function smbPedCriacaoCorpoNaLista(corpo)
    for _, permitido in ipairs(smbPedCriacaoCorposDaLista()) do
        if permitido == corpo then return true end
    end
    return false
end

function smbPedCriacaoPadrao()
    return {
        versao = SMB_PED_CRIACAO.versao,
        corpo = smbPedCriacaoCorposDaLista()[1],
        altura = SMB_PED_CRIACAO.alturaPadrao,
        busto = SMB_PED_CRIACAO.formaPadrao,
        gluteo = SMB_PED_CRIACAO.formaPadrao,
        pelos = SMB_PED_CRIACAO.pelosPadrao,
        vitiligo = SMB_PED_CRIACAO.vitiligoPadrao,
        olhoCor = SMB_PED_CRIACAO.olhoPadrao,
        olhoBranco = SMB_PED_CRIACAO.brancoPadrao,
    }
end

function smbPedCriacaoCopiar(ficha)
    local copia = {}
    for chave, valor in pairs(ficha or {}) do
        if type(valor) ~= "table" then copia[chave] = valor end
    end
    return copia
end

function smbPedCriacaoCampo(ficha, pedido, motivos, campo, minimo, maximo)
    local valor = smbPedCriacaoInteiro(pedido[campo], minimo, maximo)
    if valor == nil then
        if pedido[campo] ~= nil then motivos[#motivos + 1] = campo .. "_fora_da_faixa" end
        return
    end
    ficha[campo] = valor
end

function smbPedCriacaoSoNoSmb(ficha, motivos, campo, valorFora, rotulo)
    if ficha[campo] ~= valorFora then
        motivos[#motivos + 1] = campo .. rotulo
        ficha[campo] = valorFora
    end
end

function smbPedCriacaoNormalizar(pedido, feminino)
    local ficha = smbPedCriacaoPadrao()
    local motivos = {}
    pedido = pedido or {}
    local corpo = smbPedCriacaoInteiro(pedido.corpo, 0, #SMB_PED_CRIACAO.corpos - 1)
    if corpo ~= nil and smbPedCriacaoCorpoNaLista(corpo) then
        ficha.corpo = corpo
    elseif pedido.corpo ~= nil then
        if corpo == 0 then
            motivos[#motivos + 1] = "corpo_smb_sem_modulo"
        elseif corpo == 2 then
            if smbPedCriacaoTombAtivo() then
                motivos[#motivos + 1] = "corpo_fora_da_lista"
            else
                motivos[#motivos + 1] = "corpo_tomb_ausente"
            end
        else
            motivos[#motivos + 1] = "corpo_fora_da_lista"
        end
    end
    smbPedCriacaoCampo(ficha, pedido, motivos, "altura", 1, SMB_PED_CRIACAO.alturaDegraus)
    smbPedCriacaoCampo(ficha, pedido, motivos, "busto", 0, SMB_PED_CRIACAO.niveisForma - 1)
    smbPedCriacaoCampo(ficha, pedido, motivos, "gluteo", 0, SMB_PED_CRIACAO.niveisForma - 1)
    smbPedCriacaoCampo(ficha, pedido, motivos, "pelos", 0, SMB_PED_CRIACAO.niveisPelos - 1)
    smbPedCriacaoCampo(ficha, pedido, motivos, "vitiligo", 0, SMB_PED_CRIACAO.niveisVitiligo - 1)
    smbPedCriacaoCampo(ficha, pedido, motivos, "olhoCor", 1, #SMB_PED_CRIACAO.coresOlho)
    smbPedCriacaoCampo(ficha, pedido, motivos, "olhoBranco", 0, SMB_PED_CRIACAO.niveisBranco - 1)
    if ficha.corpo ~= 0 then
        smbPedCriacaoSoNoSmb(ficha, motivos, "altura", SMB_PED_CRIACAO.alturaPadrao, "_so_corpo_smb")
        smbPedCriacaoSoNoSmb(ficha, motivos, "busto", SMB_PED_CRIACAO.formaPadrao, "_so_corpo_smb")
        smbPedCriacaoSoNoSmb(ficha, motivos, "gluteo", SMB_PED_CRIACAO.formaPadrao, "_so_corpo_smb")
        smbPedCriacaoSoNoSmb(ficha, motivos, "pelos", 0, "_so_corpo_smb")
        smbPedCriacaoSoNoSmb(ficha, motivos, "vitiligo", 0, "_so_corpo_smb")
        smbPedCriacaoSoNoSmb(ficha, motivos, "olhoCor", SMB_PED_CRIACAO.olhoPadrao, "_so_corpo_smb")
        smbPedCriacaoSoNoSmb(ficha, motivos, "olhoBranco", SMB_PED_CRIACAO.brancoPadrao, "_so_corpo_smb")
    elseif not SMB_PED_CRIACAO.bustoGluteoNaTela then
        smbPedCriacaoSoNoSmb(ficha, motivos, "busto", SMB_PED_CRIACAO.formaPadrao, "_sem_malha")
        smbPedCriacaoSoNoSmb(ficha, motivos, "gluteo", SMB_PED_CRIACAO.formaPadrao, "_sem_malha")
    elseif not feminino then
        smbPedCriacaoSoNoSmb(ficha, motivos, "busto", SMB_PED_CRIACAO.formaPadrao, "_so_mulher")
        smbPedCriacaoSoNoSmb(ficha, motivos, "gluteo", SMB_PED_CRIACAO.formaPadrao, "_so_mulher")
    end
    return ficha, motivos
end

function smbPedCriacaoMigrarParaSmb(antiga, humanVisual, feminino)
    local pedido = smbPedCriacaoCopiar(antiga)
    pedido.corpo = 0
    pedido.altura = SMB_PED_CRIACAO.alturaPadrao
    pedido.busto = SMB_PED_CRIACAO.formaPadrao
    pedido.gluteo = SMB_PED_CRIACAO.formaPadrao
    pedido.vitiligo = 0
    pedido.pelos = 0
    if not feminino and humanVisual ~= nil and humanVisual:getBodyHairIndex() >= 0 then pedido.pelos = 1 end
    local olhos = nil
    if humanVisual ~= nil then olhos = smbPedCriacaoLerOlhos(humanVisual, feminino) end
    pedido.olhoCor = SMB_PED_CRIACAO.olhoPadrao
    if olhos ~= nil then pedido.olhoCor = olhos.olhoCor end
    pedido.olhoBranco = SMB_PED_CRIACAO.brancoPadrao
    return smbPedCriacaoNormalizar(pedido, feminino)
end

function smbPedCriacaoAleatorio(feminino, corpo)
    local pedido = smbPedCriacaoPadrao()
    pedido.corpo = corpo
    pedido.altura = ZombRand(SMB_PED_CRIACAO.alturaDegraus) + 1
    if SMB_PED_CRIACAO.bustoGluteoNaTela then
        pedido.busto = ZombRand(SMB_PED_CRIACAO.niveisForma)
        pedido.gluteo = ZombRand(SMB_PED_CRIACAO.niveisForma)
    end
    pedido.pelos = ZombRand(SMB_PED_CRIACAO.niveisPelos)
    pedido.vitiligo = 0
    if ZombRand(SMB_PED_CRIACAO.chanceVitiligo) == 0 then pedido.vitiligo = ZombRand(SMB_PED_CRIACAO.niveisVitiligo - 1) + 1 end
    pedido.olhoCor = ZombRand(#SMB_PED_CRIACAO.coresOlho) + 1
    pedido.olhoBranco = 0
    if ZombRand(SMB_PED_CRIACAO.chanceAmarelado) == 0 then pedido.olhoBranco = 1 end
    local ficha = smbPedCriacaoNormalizar(pedido, feminino)
    return ficha
end

function smbPedCriacaoByteAltura(degrau)
    return SMB_PED_CRIACAO.alturaPrimeiroByte + (degrau - 1) * SMB_PED_CRIACAO.alturaPassoByte
end

function smbPedCriacaoMetros(degrau, feminino)
    local base = SMB_PED_CRIACAO.alturaBase[smbPedCriacaoSexo(feminino)]
    return base * smbPedCriacaoByteAltura(degrau) / SMB_PED_CRIACAO.alturaByteUnidade
end

function smbPedCriacaoTexturaMarcador(ficha)
    local niveis = SMB_PED_CRIACAO.niveisForma
    return ficha.corpo * niveis * niveis + ficha.busto * niveis + ficha.gluteo
end

function smbPedCriacaoParaFloat(byte)
    return (byte + 0.5) / 255
end

function smbPedCriacaoParaByte(valor)
    return math.floor(valor * 255 + 0.25)
end

function smbPedCriacaoLimitar(valor, minimo, maximo)
    if valor < minimo then return minimo end
    if valor > maximo then return maximo end
    return valor
end

function smbPedCriacaoTom(humanVisual)
    return smbPedCriacaoLimitar(humanVisual:getSkinTextureIndex() + 1, 1, SMB_PED_CRIACAO.tons)
end

function smbPedCriacaoTipoVitiligo(feminino, tom)
    return SMB_PED_CRIACAO.vitiligo[smbPedCriacaoSexo(feminino)] .. tostring(tom)
end

function smbPedCriacaoTipos()
    if SMB_PED_CRIACAO_TIPOS ~= nil then return SMB_PED_CRIACAO_TIPOS end
    local tipos = {SMB_PED_CRIACAO.marcador, SMB_PED_CRIACAO.pelos.homem, SMB_PED_CRIACAO.pelos.mulher}
    for tom = 1, SMB_PED_CRIACAO.tons do
        tipos[#tipos + 1] = smbPedCriacaoTipoVitiligo(false, tom)
        tipos[#tipos + 1] = smbPedCriacaoTipoVitiligo(true, tom)
    end
    SMB_PED_CRIACAO_TIPOS = tipos
    return tipos
end

function smbPedCriacaoAchar(humanVisual, tipo)
    local lista = humanVisual:getBodyVisuals()
    for indice = 0, lista:size() - 1 do
        local item = lista:get(indice)
        if item ~= nil and item:getItemType() == tipo then return item, indice end
    end
    return nil, -1
end

function smbPedCriacaoLerTinta(item)
    local cor = item:getTint()
    if cor == nil then return nil end
    return {
        r = smbPedCriacaoParaByte(cor:getRedFloat()),
        g = smbPedCriacaoParaByte(cor:getGreenFloat()),
        b = smbPedCriacaoParaByte(cor:getBlueFloat()),
    }
end

function smbPedCriacaoLerMarcador(humanVisual)
    local marcador = smbPedCriacaoAchar(humanVisual, SMB_PED_CRIACAO.marcador)
    if marcador == nil then return nil end
    local niveis = SMB_PED_CRIACAO.niveisForma
    local codigo = marcador:getBaseTexture()
    local tinta = smbPedCriacaoLerTinta(marcador) or {r = 0, g = 0, b = 0}
    return {
        codigo = codigo,
        corpo = math.floor(codigo / (niveis * niveis)),
        busto = math.floor(codigo / niveis) % niveis,
        gluteo = codigo % niveis,
        alturaByte = tinta.b,
        peso = tinta.r,
        forca = tinta.g,
    }
end

function smbPedCriacaoPedidoDoVisual(humanVisual, feminino)
    local lido = smbPedCriacaoLerMarcador(humanVisual)
    if lido == nil then return nil end
    local pedido = {corpo = lido.corpo, busto = lido.busto, gluteo = lido.gluteo, pelos = 0, vitiligo = 0}
    local deslocado = lido.alturaByte - SMB_PED_CRIACAO.alturaPrimeiroByte
    if deslocado >= 0 and deslocado % SMB_PED_CRIACAO.alturaPassoByte == 0 then
        pedido.altura = deslocado / SMB_PED_CRIACAO.alturaPassoByte + 1
    end
    local pelos = smbPedCriacaoAchar(humanVisual, SMB_PED_CRIACAO.pelos[smbPedCriacaoSexo(feminino)])
    if pelos ~= nil then pedido.pelos = pelos:getBaseTexture() + 1 end
    local vitiligo = smbPedCriacaoAchar(humanVisual, smbPedCriacaoTipoVitiligo(feminino, smbPedCriacaoTom(humanVisual)))
    if vitiligo ~= nil then pedido.vitiligo = vitiligo:getBaseTexture() + 1 end
    local olhos = smbPedCriacaoLerOlhos(humanVisual, feminino)
    if olhos ~= nil then
        pedido.olhoCor = olhos.olhoCor
        pedido.olhoBranco = olhos.olhoBranco
    end
    return pedido
end

function smbPedCriacaoRemover(humanVisual)
    local antes = smbPedCriacaoLerMarcador(humanVisual)
    for _, tipo in ipairs(smbPedCriacaoTipos()) do
        while humanVisual:removeBodyVisualFromItemType(tipo) ~= nil do end
    end
    return antes
end

function smbPedCriacaoTintaPelos(humanVisual, feminino)
    local cor = humanVisual:getHairColor()
    local r, g, b = SMB_PED_CRIACAO.corCabeloPadrao.r, SMB_PED_CRIACAO.corCabeloPadrao.g, SMB_PED_CRIACAO.corCabeloPadrao.b
    if cor ~= nil then
        r, g, b = cor:getRedFloat(), cor:getGreenFloat(), cor:getBlueFloat()
    end
    local pele = SMB_PED_CRIACAO.lumPele[smbPedCriacaoSexo(feminino)][smbPedCriacaoTom(humanVisual)]
    local teto = SMB_PED_CRIACAO.tetoPelo * pele
    local luminancia = 0.299 * r + 0.587 * g + 0.114 * b
    local fator = 1
    if luminancia > teto then fator = teto / luminancia end
    return ImmutableColor.new(r * fator, g * fator, b * fator, 1)
end

function smbPedCriacaoItemPronto(tipo)
    local item = ScriptManager.instance:FindItem(tipo)
    return item ~= nil and item:getClothingItemAsset() ~= nil
end

function smbPedCriacaoTiposOlhos(feminino)
    return SMB_PED_CRIACAO.olhos[smbPedCriacaoSexo(feminino)]
end

function smbPedCriacaoOlhosProntos(feminino)
    local tipos = smbPedCriacaoTiposOlhos(feminino)
    return smbPedCriacaoItemPronto(tipos.branco) and smbPedCriacaoItemPronto(tipos.olhar)
end

function smbPedCriacaoTintaBranco(humanVisual, feminino, variacao)
    local base = SMB_PED_CRIACAO.tintaBranco[smbPedCriacaoSexo(feminino)][smbPedCriacaoTom(humanVisual)]
    if variacao == 1 then
        local mult = SMB_PED_CRIACAO.multAmarelado
        return {base[1] * mult.r, base[2] * mult.g, base[3] * mult.b}
    end
    return {base[1], base[2], base[3]}
end

function smbPedCriacaoLerOlhos(humanVisual, feminino)
    local tipos = smbPedCriacaoTiposOlhos(feminino)
    local olhar = smbPedCriacaoAchar(humanVisual, tipos.olhar)
    local branco = smbPedCriacaoAchar(humanVisual, tipos.branco)
    if olhar == nil or branco == nil then return nil end
    local escolha = olhar:getTextureChoice()
    if type(escolha) ~= "number" or escolha < 0 then return nil end
    local lido = {olhoCor = math.floor(escolha / SMB_PED_CRIACAO.olhares) + 1, olhoBranco = 0}
    local tinta = branco:getTint()
    if tinta ~= nil then
        local limpo = smbPedCriacaoTintaBranco(humanVisual, feminino, 0)
        local amarelo = smbPedCriacaoTintaBranco(humanVisual, feminino, 1)
        local azul = tinta:getBlueFloat()
        if math.abs(azul - amarelo[3]) < math.abs(azul - limpo[3]) then lido.olhoBranco = 1 end
    end
    return lido
end

function smbPedCriacaoAplicarOlhos(humanVisual, ficha, feminino)
    if ficha.corpo ~= 0 or not smbPedCriacaoOlhosProntos(feminino) then return false end
    local tipos = smbPedCriacaoTiposOlhos(feminino)
    for _, tipo in ipairs({tipos.branco, tipos.olhar}) do
        if not humanVisual:hasBodyVisualFromItemType(tipo) then humanVisual:addBodyVisualFromItemType(tipo) end
    end
    local olhar = smbPedCriacaoAchar(humanVisual, tipos.olhar)
    local branco = smbPedCriacaoAchar(humanVisual, tipos.branco)
    if olhar == nil or branco == nil then return false end
    olhar:setTextureChoice((ficha.olhoCor - 1) * SMB_PED_CRIACAO.olhares)
    branco:setTextureChoice(0)
    local tinta = smbPedCriacaoTintaBranco(humanVisual, feminino, ficha.olhoBranco)
    branco:setTint(ImmutableColor.new(tinta[1], tinta[2], tinta[3], 1))
    return true
end

function smbPedCriacaoAplicar(humanVisual, ficha, feminino, fisico, comOlhos)
    if not smbPedCriacaoItemPronto(SMB_PED_CRIACAO.marcador) then return false end
    local antes = smbPedCriacaoRemover(humanVisual)
    local peso, forca = 0, 0
    if fisico ~= nil then
        peso, forca = fisico.peso, fisico.forca
    elseif antes ~= nil then
        peso, forca = antes.peso, antes.forca
    end
    local marcador = humanVisual:addBodyVisualFromItemType(SMB_PED_CRIACAO.marcador)
    if marcador == nil then return false end
    marcador:setBaseTexture(smbPedCriacaoTexturaMarcador(ficha))
    marcador:setTint(ImmutableColor.new(smbPedCriacaoParaFloat(peso), smbPedCriacaoParaFloat(forca), smbPedCriacaoParaFloat(smbPedCriacaoByteAltura(ficha.altura)), 1))
    if ficha.corpo ~= 0 then return true end
    humanVisual:setBodyHairIndex(-1)
    if ficha.pelos > 0 then
        local pelos = humanVisual:addBodyVisualFromItemType(SMB_PED_CRIACAO.pelos[smbPedCriacaoSexo(feminino)])
        if pelos ~= nil then
            pelos:setBaseTexture(ficha.pelos - 1)
            pelos:setTint(smbPedCriacaoTintaPelos(humanVisual, feminino))
        end
    end
    if ficha.vitiligo > 0 then
        local vitiligo = humanVisual:addBodyVisualFromItemType(smbPedCriacaoTipoVitiligo(feminino, smbPedCriacaoTom(humanVisual)))
        if vitiligo ~= nil then vitiligo:setBaseTexture(ficha.vitiligo - 1) end
    end
    if comOlhos then smbPedCriacaoAplicarOlhos(humanVisual, ficha, feminino) end
    return true
end

function smbPedCriacaoConferir(humanVisual, ficha, feminino, fisico, comOlhos)
    local lido = smbPedCriacaoLerMarcador(humanVisual)
    if lido == nil then return false, "sem_marcador" end
    if lido.codigo ~= smbPedCriacaoTexturaMarcador(ficha) then return false, "marcador_corpo" end
    if lido.alturaByte ~= smbPedCriacaoByteAltura(ficha.altura) then return false, "marcador_altura" end
    if fisico ~= nil and (lido.peso ~= fisico.peso or lido.forca ~= fisico.forca) then return false, "marcador_fisico" end
    local smb = ficha.corpo == 0
    if smb and humanVisual:getBodyHairIndex() ~= -1 then return false, "pelo_no_peito" end
    local sexo = smbPedCriacaoSexo(feminino)
    local outro = smbPedCriacaoSexo(not feminino)
    local pelos, indicePelos = smbPedCriacaoAchar(humanVisual, SMB_PED_CRIACAO.pelos[sexo])
    if smbPedCriacaoAchar(humanVisual, SMB_PED_CRIACAO.pelos[outro]) ~= nil then return false, "pelos_do_outro_sexo" end
    if smb and ficha.pelos > 0 then
        if pelos == nil then return false, "sem_pelos" end
        if pelos:getBaseTexture() ~= ficha.pelos - 1 then return false, "pelos_nivel" end
    elseif pelos ~= nil then
        return false, "pelos_sobrando"
    end
    local tipoVitiligo = smbPedCriacaoTipoVitiligo(feminino, smbPedCriacaoTom(humanVisual))
    for _, tipo in ipairs(smbPedCriacaoTipos()) do
        if string.find(tipo, "Vitiligo", 1, true) and tipo ~= tipoVitiligo and smbPedCriacaoAchar(humanVisual, tipo) ~= nil then return false, "vitiligo_de_outro_tom" end
    end
    local vitiligo, indiceVitiligo = smbPedCriacaoAchar(humanVisual, tipoVitiligo)
    if smb and ficha.vitiligo > 0 then
        if vitiligo == nil then return false, "sem_vitiligo" end
        if vitiligo:getBaseTexture() ~= ficha.vitiligo - 1 then return false, "vitiligo_nivel" end
        if pelos ~= nil and indicePelos > indiceVitiligo then return false, "ordem_das_camadas" end
    elseif vitiligo ~= nil then
        return false, "vitiligo_sobrando"
    end
    if comOlhos and smb and smbPedCriacaoOlhosProntos(feminino) then
        local olhos = smbPedCriacaoLerOlhos(humanVisual, feminino)
        if olhos == nil then return false, "sem_olhos" end
        if olhos.olhoCor ~= ficha.olhoCor then return false, "olho_cor" end
        if olhos.olhoBranco ~= ficha.olhoBranco then return false, "olho_branco" end
    end
    return true, "igual"
end

function smbPedCriacaoCodificarPreset(ficha)
    return table.concat({
        "v" .. tostring(SMB_PED_CRIACAO.versao),
        SMB_PED_CRIACAO.corpos[ficha.corpo + 1],
        tostring(ficha.altura),
        tostring(ficha.busto),
        tostring(ficha.gluteo),
        tostring(ficha.pelos),
        tostring(ficha.vitiligo),
        tostring(ficha.olhoCor),
        tostring(ficha.olhoBranco),
    }, ",")
end

function smbPedCriacaoLerPreset(texto)
    if type(texto) ~= "string" then return nil end
    local partes = {}
    for parte in string.gmatch(texto, "([^,]+)") do partes[#partes + 1] = parte end
    if partes[1] ~= "v1" or #partes < 9 then return nil end
    local corpo = nil
    for indice, nome in ipairs(SMB_PED_CRIACAO.corpos) do
        if nome == partes[2] then corpo = indice - 1 end
    end
    return {
        versao = 1,
        corpo = corpo,
        altura = tonumber(partes[3]),
        busto = tonumber(partes[4]),
        gluteo = tonumber(partes[5]),
        pelos = tonumber(partes[6]),
        vitiligo = tonumber(partes[7]),
        olhoCor = tonumber(partes[8]),
        olhoBranco = tonumber(partes[9]),
    }
end

function smbPedCriacaoResumo(ficha)
    if ficha == nil then return "nil" end
    return smbPedCriacaoCodificarPreset(ficha)
end
