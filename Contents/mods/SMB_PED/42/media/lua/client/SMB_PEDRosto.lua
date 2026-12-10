--        __     __
-- _|_   (_ ||\/|__) /\ _ _ _ _|   _
--  |    __)||  |__)/--|_| (_(_||_|/_
--                     |

local SMB_PED_ROSTO_MODULO = "SMBPED" -- Modulo dos comandos de rede do rosto.
local SMB_PED_ROSTO_COMANDO = "atuacao" -- Comando de rede da atuacao: so o codigo e o tempo dela.
local SMB_PED_ROSTO_TINTAS_KATE = {{1.0, 1.0, 1.0}, {1.0, 1.0, 1.0}, {0.9891, 0.9887, 0.988}, {0.6951, 0.6866, 0.6739}, {0.537, 0.5271, 0.5121}} -- Tinta do branco do olho limpo da Kate por tom de pele (rosto-kate-v1, dados/rosto_kate.json, branco 0).
local SMB_PED_ROSTO_CORPOS = { -- Itens de corpo do rosto por corpo: branco (recebe a tinta), olhar (iris) e o prefixo da expressao (o tom vem no fim do nome).
    bob = {branco = "Base.SMB_PED_Branco", olhar = "Base.SMB_PED_Olhar", expressao = "Base.SMB_PED_Expressao"},
    kate = {branco = "Base.SMB_PED_KateBranco", olhar = "Base.SMB_PED_KateOlhar", expressao = "Base.SMB_PED_KateExpressao"},
}
local SMB_PED_ROSTO_ATUACOES = 7 -- Atuacoes do rosto vivo v1, codigo 0 a 6: neutro, dor, panico, cansaco, mira, sono, grito.
local SMB_PED_ROSTO_HUMOR = {[1] = true, [2] = true, [3] = true} -- Atuacoes de humor fora do neutro: o dono reenvia para quem chega perto depois.
local SMB_PED_ROSTO_REENVIO_MS = 10000 -- Intervalo do reenvio do humor fora do neutro.
local SMB_PED_ROSTO_PECAS_MS = 1000 -- Intervalo da conferencia das pecas do rosto em cada jogador visto.
local SMB_PED_ROSTO_DECORRIDO_MAX = 86400 -- Tempo maximo aceito numa atuacao recebida, em segundos.
SMB_PED_ROSTO_VIVO = {codigo = 0, desdeMs = 0, enviadoMs = 0, pecasMs = 0, postas = {}, preparado = nil, ultimaCarga = nil, recebidos = 0, enviados = 0} -- Atuacao do jogador local e desde quando, ultimo envio, pecas ja postas por jogador, texturas preparadas no Java e a ultima carga recebida (para a sonda).

function smbPedRostoChave(jogador)
    return tostring(jogador:getOnlineID()) .. ":" .. tostring(jogador:getUsername())
end

function smbPedRostoTomDe(visual)
    local tom = visual:getSkinTextureIndex()
    if tom == nil or tom < 0 or tom >= SMB_PED_ROSTO_TONS then
        tom = 0
    end
    return tom
end

function smbPedRostoTirarDoOutro(visual, itens, tomFica)
    local tirou = false
    local tipos = {itens.branco, itens.olhar}
    for tom = 0, SMB_PED_ROSTO_TONS - 1 do
        if tom ~= tomFica then table.insert(tipos, itens.expressao .. tostring(tom)) end
    end
    for _, tipo in ipairs(tipos) do
        if visual:hasBodyVisualFromItemType(tipo) then
            visual:removeBodyVisualFromItemType(tipo)
            tirou = true
        end
    end
    return tirou
end

function smbPedRostoCorDoVisual(visual, itens)
    local lista = visual:getBodyVisuals()
    for i = 0, lista:size() - 1 do
        local item = lista:get(i)
        if item ~= nil and item:getItemType() == itens.olhar then
            local escolha = item:getTextureChoice()
            if type(escolha) == "number" and escolha >= 0 then
                return math.min(math.floor(escolha / SMB_PED_ROSTO_OLHARES), SMB_PED_ROSTO_CORES - 1)
            end
        end
    end
    return SMB_PED_ROSTO_COR_PADRAO
end

function smbPedRostoJavaAtivo()
    return type(smbPedLigado) == "function"
end

function smbPedRostoTemCorpoDoBody(jogador)
    if type(smbPedFichaDe) ~= "function" then return false end
    local ok, ficha = pcall(smbPedFichaDe, jogador)
    return ok and ficha ~= nil
end

function smbPedRostoTirarTudo(jogador, visual)
    local tirou = smbPedRostoTirarDoOutro(visual, SMB_PED_ROSTO_CORPOS.bob, -1)
    tirou = smbPedRostoTirarDoOutro(visual, SMB_PED_ROSTO_CORPOS.kate, -1) or tirou
    if tirou then jogador:resetModelNextFrame() end
    SMB_PED_ROSTO_VIVO.postas[smbPedRostoChave(jogador)] = nil
end

function smbPedRostoPorPecas(jogador)
    local visual = jogador:getHumanVisual()
    if visual == nil then
        return
    end
    if not smbPedRostoJavaAtivo() or not smbPedRostoTemCorpoDoBody(jogador) then
        smbPedRostoTirarTudo(jogador, visual)
        return
    end
    local mulher = jogador:isFemale()
    local itens = mulher and SMB_PED_ROSTO_CORPOS.kate or SMB_PED_ROSTO_CORPOS.bob
    local outro = mulher and SMB_PED_ROSTO_CORPOS.bob or SMB_PED_ROSTO_CORPOS.kate
    local chave = smbPedRostoChave(jogador)
    local tom = smbPedRostoTomDe(visual)
    local cor = smbPedRostoCorDoVisual(visual, itens)
    local marca = (mulher and "kate" or "bob") .. tostring(tom * 100 + cor * 10)
    local itemExpressao = itens.expressao .. tostring(tom)
    local completo = visual:hasBodyVisualFromItemType(itens.branco) and visual:hasBodyVisualFromItemType(itens.olhar)
        and visual:hasBodyVisualFromItemType(itemExpressao)
    if SMB_PED_ROSTO_VIVO.postas[chave] == marca and completo then
        return
    end
    smbPedRostoTirarDoOutro(visual, outro, -1)
    for velho = 0, SMB_PED_ROSTO_TONS - 1 do
        local tipo = itens.expressao .. tostring(velho)
        if velho ~= tom and visual:hasBodyVisualFromItemType(tipo) then
            visual:removeBodyVisualFromItemType(tipo)
        end
    end
    local tinhaOlhar = visual:hasBodyVisualFromItemType(itens.olhar)
    local tinhaBranco = visual:hasBodyVisualFromItemType(itens.branco)
    for _, tipo in ipairs({itens.branco, itens.olhar, itemExpressao}) do
        if not visual:hasBodyVisualFromItemType(tipo) then
            visual:addBodyVisualFromItemType(tipo)
        end
    end
    local tinta = mulher and SMB_PED_ROSTO_TINTAS_KATE[tom + 1] or SMB_PED_ROSTO_TINTAS[tom + 1][1]
    local lista = visual:getBodyVisuals()
    for i = 0, lista:size() - 1 do
        local item = lista:get(i)
        local tipo = item:getItemType()
        if tipo == itens.olhar then
            if not tinhaOlhar then item:setTextureChoice(cor * SMB_PED_ROSTO_OLHARES) end
        elseif tipo == itemExpressao then
            item:setTextureChoice(0)
        elseif tipo == itens.branco then
            item:setTextureChoice(0)
            if not tinhaBranco then item:setTint(ImmutableColor.new(tinta[1], tinta[2], tinta[3], 1)) end
        end
    end
    jogador:resetModelNextFrame()
    SMB_PED_ROSTO_VIVO.postas[chave] = marca
end

function smbPedRostoEnviar(jogador, decorrido)
    SMB_PED_ROSTO_VIVO.enviadoMs = getTimestampMs()
    if not isClient() then
        return
    end
    sendClientCommand(jogador, SMB_PED_ROSTO_MODULO, SMB_PED_ROSTO_COMANDO, {c = SMB_PED_ROSTO_VIVO.codigo, t = decorrido})
    SMB_PED_ROSTO_VIVO.enviados = SMB_PED_ROSTO_VIVO.enviados + 1
end

function smbPedRostoAtuar(codigo)
    local jogador = getSpecificPlayer(0)
    if jogador == nil or type(smbPedRostoTocar) ~= "function" or codigo == nil or codigo < 0 or codigo >= SMB_PED_ROSTO_ATUACOES then
        return false
    end
    if not smbPedRostoTocar(jogador, codigo, 0) then
        return false
    end
    SMB_PED_ROSTO_VIVO.codigo = codigo
    SMB_PED_ROSTO_VIVO.desdeMs = getTimestampMs()
    smbPedRostoEnviar(jogador, 0)
    return true
end

function smbPedRostoJogadorDoId(id)
    local lista = getOnlinePlayers()
    if lista == nil then
        return nil
    end
    for i = 0, lista:size() - 1 do
        local outro = lista:get(i)
        if outro ~= nil and outro:getOnlineID() == id then
            return outro
        end
    end
    return nil
end

function smbPedRostoRecebido(modulo, comando, args)
    if modulo ~= SMB_PED_ROSTO_MODULO or comando ~= SMB_PED_ROSTO_COMANDO or args == nil then
        return
    end
    local campos = {}
    for chave, _ in pairs(args) do
        table.insert(campos, tostring(chave))
    end
    table.sort(campos)
    SMB_PED_ROSTO_VIVO.ultimaCarga = table.concat(campos, ",")
    local id, c, t = tonumber(args.id), tonumber(args.c), tonumber(args.t)
    if id == nil or c == nil or t == nil or c ~= math.floor(c) or c < 0 or c >= SMB_PED_ROSTO_ATUACOES or t < 0 or t > SMB_PED_ROSTO_DECORRIDO_MAX then
        return
    end
    local outro = smbPedRostoJogadorDoId(id)
    if outro == nil or outro:isLocalPlayer() or type(smbPedRostoTocar) ~= "function" then
        return
    end
    if smbPedRostoTocar(outro, c, t) then
        SMB_PED_ROSTO_VIVO.recebidos = SMB_PED_ROSTO_VIVO.recebidos + 1
    end
end

function smbPedRostoTique()
    local agora = getTimestampMs()
    if SMB_PED_ROSTO_VIVO.preparado == nil and type(smbPedRostoPreparar) == "function" then
        SMB_PED_ROSTO_VIVO.preparado = smbPedRostoPreparar()
    end
    local jogador = getSpecificPlayer(0)
    if agora - SMB_PED_ROSTO_VIVO.pecasMs >= SMB_PED_ROSTO_PECAS_MS then
        SMB_PED_ROSTO_VIVO.pecasMs = agora
        if jogador ~= nil and not jogador:isDead() then
            smbPedRostoPorPecas(jogador)
        end
        local outros = getOnlinePlayers()
        if outros ~= nil then
            for i = 0, outros:size() - 1 do
                local outro = outros:get(i)
                if outro ~= nil and outro ~= jogador and not outro:isLocalPlayer() then
                    smbPedRostoPorPecas(outro)
                end
            end
        end
    end
    if jogador ~= nil and SMB_PED_ROSTO_HUMOR[SMB_PED_ROSTO_VIVO.codigo] and agora - SMB_PED_ROSTO_VIVO.enviadoMs >= SMB_PED_ROSTO_REENVIO_MS then
        smbPedRostoEnviar(jogador, (agora - SMB_PED_ROSTO_VIVO.desdeMs) / 1000)
    end
end

Events.OnTick.Add(smbPedRostoTique)
Events.OnServerCommand.Add(smbPedRostoRecebido)
