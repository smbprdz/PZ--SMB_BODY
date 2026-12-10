--        __     __
-- _|_   (_ ||\/|__) /\ _ _ _ _|   _
--  |    __)||  |__)/--|_| (_(_||_|/_
--                     |

if isClient() then return end

require "SMB_PED_CriacaoDados"

local SMB_PED_FICHA_TOLERANCIA = 0.05 -- Horas de mundo de folga para reconhecer o mesmo personagem pelo instante em que nasceu.
local SMB_PED_FICHA_ESPERA_ENTRADA = 3 -- Minutos de jogo entre a entrada e a primeira conferencia, para o pedido da criacao chegar antes.
local SMB_PED_FICHA_VISTOS = {} -- Minutos online de cada chave desde a entrada, refeito a cada minuto de jogo.
local SMB_PED_FICHA_LEGADO = {} -- Chaves ja registradas como personagem anterior ao PED, para avisar uma vez so.

function smbPedFichaLog(texto)
    print("[SMB_PED] ficha " .. tostring(texto))
end

function smbPedFichaTabela()
    return ModData.getOrCreate(SMB_PED_CRIACAO.tabela)
end

function smbPedFichaChave(jogador)
    if isServer() then return jogador:getUsername() end
    return "local_" .. tostring(jogador:getPlayerNum())
end

function smbPedFichaNascimento(jogador)
    return getGameTime():getWorldAgeHours() - jogador:getHoursSurvived()
end

function smbPedFichaMesmoPersonagem(ficha, jogador)
    if type(ficha) ~= "table" or type(ficha.nascimento) ~= "number" then return false end
    return math.abs(ficha.nascimento - smbPedFichaNascimento(jogador)) <= SMB_PED_FICHA_TOLERANCIA
end

function smbPedFichaEscala(jogador)
    if jogador == nil or jogador:isDead() then return nil end
    local ficha = smbPedFichaTabela()[smbPedFichaChave(jogador)]
    if not smbPedFichaMesmoPersonagem(ficha, jogador) then return nil end
    if ficha.corpo == 1 or ficha.corpo == 2 then return 1 end
    if ficha.corpo ~= 0 then return nil end
    local degrau = smbPedCriacaoInteiro(ficha.altura, 1, SMB_PED_CRIACAO.alturaDegraus)
    if degrau == nil then return nil end
    return smbPedCriacaoByteAltura(degrau) / SMB_PED_CRIACAO.alturaByteUnidade
end

function smbPedFichaFisico(jogador)
    local peso = math.floor(jogador:getNutrition():getWeight() + 0.5)
    local forca = jogador:getPerkLevel(Perks.Strength)
    return {peso = smbPedCriacaoLimitar(peso, 0, 255), forca = smbPedCriacaoLimitar(forca, 0, 255)}
end

function smbPedFichaPublicar(jogador)
    if isServer() then
        jogador:resetModelNextFrame()
        sendHumanVisual(jogador)
        return
    end
    jogador:resetModel()
    triggerEvent("OnClothingUpdated", jogador)
end

function smbPedFichaTexto(motivos)
    if motivos == nil or #motivos == 0 then return "" end
    return table.concat(motivos, ",")
end

function smbPedFichaRegistro(ficha, nascimento, sexo, origem, motivos, autor)
    local registro = smbPedCriacaoCopiar(ficha)
    registro.nascimento = nascimento
    registro.sexo = sexo
    registro.origem = origem
    registro.motivos = smbPedFichaTexto(motivos)
    registro.autor = autor or ""
    registro.quando = getGameTime():getWorldAgeHours()
    return registro
end

function smbPedFichaGravar(jogador, ficha, origem, motivos, autor)
    local registro = smbPedFichaRegistro(ficha, smbPedFichaNascimento(jogador), smbPedCriacaoSexo(jogador:isFemale()), origem, motivos, autor)
    smbPedFichaTabela()[smbPedFichaChave(jogador)] = registro
    return registro
end

function smbPedFichaAplicar(jogador, ficha)
    local aplicou = smbPedCriacaoAplicar(jogador:getHumanVisual(), ficha, jogador:isFemale(), smbPedFichaFisico(jogador), true)
    if not aplicou then
        smbPedFichaLog("sem_itens|" .. smbPedFichaChave(jogador) .. "|visual_intocado")
        return false
    end
    smbPedFichaPublicar(jogador)
    return true
end

function smbPedFichaResponder(jogador, comando, args)
    args.usuario = smbPedFichaChave(jogador)
    if isServer() then
        sendServerCommand(jogador, SMB_PED_CRIACAO.modulo, comando, args)
        return
    end
    if type(smbPedCriacaoReceber) == "function" then smbPedCriacaoReceber(comando, args) end
end

function smbPedFichaMesmasEscolhas(ficha, outra)
    for _, campo in ipairs({"corpo", "altura", "busto", "gluteo", "pelos", "vitiligo", "olhoCor", "olhoBranco"}) do
        if ficha[campo] ~= outra[campo] then return false end
    end
    return true
end

function smbPedFichaPedido(jogador, pedido)
    if jogador == nil then return end
    if type(pedido) ~= "table" then pedido = {} end
    local chave = smbPedFichaChave(jogador)
    local atual = smbPedFichaTabela()[chave]
    local ficha, motivos = smbPedCriacaoNormalizar(pedido, jogador:isFemale())
    if smbPedFichaMesmoPersonagem(atual, jogador) and atual.origem ~= "visual" then
        if atual.origem == "criacao" and smbPedFichaMesmasEscolhas(atual, ficha) then
            local repetido = "aceito"
            if atual.motivos ~= "" then repetido = "corrigido" end
            smbPedFichaLog("reenvio|" .. chave .. "|" .. repetido)
            smbPedFichaResponder(jogador, "ficha", {estado = repetido, motivos = atual.motivos, ficha = smbPedCriacaoCopiar(atual)})
            return
        end
        smbPedFichaLog("recusado|" .. chave .. "|ja_registrada|" .. smbPedCriacaoResumo(atual))
        smbPedFichaResponder(jogador, "ficha", {estado = "recusado", motivos = "ja_registrada", ficha = smbPedCriacaoCopiar(atual)})
        return
    end
    local registro = smbPedFichaGravar(jogador, ficha, "criacao", motivos)
    local estado = "aceito"
    if #motivos > 0 then estado = "corrigido" end
    if not smbPedFichaAplicar(jogador, ficha) then estado = estado .. "_sem_marcador" end
    smbPedFichaLog(estado .. "|" .. chave .. "|" .. smbPedCriacaoResumo(ficha) .. "|" .. smbPedFichaTexto(motivos))
    smbPedFichaResponder(jogador, "ficha", {estado = estado, motivos = smbPedFichaTexto(motivos), ficha = smbPedCriacaoCopiar(registro)})
end

function smbPedFichaAdotar(jogador, chave)
    local feminino = jogador:isFemale()
    local pedido = smbPedCriacaoPedidoDoVisual(jogador:getHumanVisual(), feminino)
    if pedido == nil then
        if not SMB_PED_FICHA_LEGADO[chave] then
            SMB_PED_FICHA_LEGADO[chave] = true
            smbPedFichaLog("legado|" .. chave .. "|sem_marcador")
        end
        return nil
    end
    local origem = "visual"
    local ficha, motivos
    if pedido.corpo ~= 0 and smbPedCriacaoCorpoSmbAtivo() then
        origem = "migrado"
        ficha, motivos = smbPedCriacaoMigrarParaSmb(pedido, jogador:getHumanVisual(), feminino)
    else
        ficha, motivos = smbPedCriacaoNormalizar(pedido, feminino)
    end
    local registro = smbPedFichaGravar(jogador, ficha, origem, motivos)
    smbPedFichaLog("adotado|" .. chave .. "|" .. origem .. "|" .. smbPedCriacaoResumo(ficha) .. "|" .. smbPedFichaTexto(motivos))
    return registro
end

function smbPedFichaMigrar(jogador, chave, antiga)
    local feminino = jogador:isFemale()
    local ficha, motivos = smbPedCriacaoMigrarParaSmb(antiga, jogador:getHumanVisual(), feminino)
    local nascimento = antiga.nascimento
    if type(nascimento) ~= "number" then nascimento = smbPedFichaNascimento(jogador) end
    local registro = smbPedFichaRegistro(ficha, nascimento, smbPedCriacaoSexo(feminino), "migrado", motivos)
    smbPedFichaTabela()[chave] = registro
    smbPedFichaLog("migrado|" .. chave .. "|" .. smbPedCriacaoResumo(antiga) .. "|" .. smbPedCriacaoResumo(ficha) .. "|" .. smbPedFichaTexto(motivos))
    return registro
end

function smbPedFichaReafirmar(jogador, causa)
    if jogador == nil or jogador:isDead() then return "sem_jogador" end
    local chave = smbPedFichaChave(jogador)
    local ficha = smbPedFichaTabela()[chave]
    if not smbPedFichaMesmoPersonagem(ficha, jogador) then
        ficha = smbPedFichaAdotar(jogador, chave)
        if ficha == nil then return "legado" end
    end
    if ficha.corpo ~= 0 and smbPedCriacaoCorpoSmbAtivo() then ficha = smbPedFichaMigrar(jogador, chave, ficha) end
    local igual, motivo = smbPedCriacaoConferir(jogador:getHumanVisual(), ficha, jogador:isFemale(), smbPedFichaFisico(jogador), true)
    if igual then return "igual" end
    if not smbPedFichaAplicar(jogador, ficha) then return "sem_itens" end
    smbPedFichaLog("reafirmado|" .. chave .. "|" .. tostring(motivo) .. "|" .. tostring(causa))
    return "reafirmado:" .. tostring(motivo)
end

function smbPedFichaJogadores()
    local lista = {}
    if isServer() then
        local online = getOnlinePlayers()
        for indice = 0, online:size() - 1 do lista[#lista + 1] = online:get(indice) end
        return lista
    end
    for indice = 0, getNumActivePlayers() - 1 do
        local jogador = getSpecificPlayer(indice)
        if jogador ~= nil then lista[#lista + 1] = jogador end
    end
    return lista
end

function smbPedFichaAcharJogador(chave)
    for _, jogador in ipairs(smbPedFichaJogadores()) do
        if smbPedFichaChave(jogador) == chave then return jogador end
    end
    return nil
end

function smbPedFichaPodeAdministrar(autor)
    if not isServer() then return true end
    local papel = autor:getRole()
    return papel ~= nil and papel:hasCapability(Capability.CanModifyPlayerStatsInThePlayerStatsUI)
end

function smbPedFichaAdmin(autor, args)
    if autor == nil or type(args) ~= "table" then return end
    local alvoChave = tostring(args.usuario or "")
    if not smbPedFichaPodeAdministrar(autor) then
        smbPedFichaLog("admin_recusado|" .. smbPedFichaChave(autor) .. "|" .. alvoChave .. "|sem_capacidade")
        smbPedFichaResponder(autor, "admin", {estado = "recusado", motivos = "sem_capacidade", alvo = alvoChave})
        return
    end
    local tabela = smbPedFichaTabela()
    local atual = tabela[alvoChave]
    if type(atual) ~= "table" then
        smbPedFichaResponder(autor, "admin", {estado = "recusado", motivos = "sem_ficha", alvo = alvoChave})
        return
    end
    local pedido = smbPedCriacaoCopiar(atual)
    if type(args.campos) == "table" then
        for campo, valor in pairs(args.campos) do pedido[campo] = valor end
    end
    local alvo = smbPedFichaAcharJogador(alvoChave)
    local feminino = atual.sexo == "mulher"
    if alvo ~= nil then feminino = alvo:isFemale() end
    local ficha, motivos = smbPedCriacaoNormalizar(pedido, feminino)
    local registro = smbPedFichaRegistro(ficha, atual.nascimento, smbPedCriacaoSexo(feminino), "admin", motivos, smbPedFichaChave(autor))
    tabela[alvoChave] = registro
    if alvo ~= nil then smbPedFichaAplicar(alvo, ficha) end
    local estado = "aceito"
    if #motivos > 0 then estado = "corrigido" end
    smbPedFichaLog("admin_" .. estado .. "|" .. smbPedFichaChave(autor) .. "|" .. alvoChave .. "|" .. smbPedCriacaoResumo(ficha) .. "|" .. smbPedFichaTexto(motivos) .. "|online=" .. tostring(alvo ~= nil))
    smbPedFichaResponder(autor, "admin", {estado = estado, motivos = smbPedFichaTexto(motivos), alvo = alvoChave, ficha = smbPedCriacaoCopiar(registro)})
end

function smbPedFichaAoComando(modulo, comando, jogador, args)
    if modulo ~= SMB_PED_CRIACAO.modulo then return end
    if comando == "ficha" then
        smbPedFichaPedido(jogador, args)
    elseif comando == "admin" then
        smbPedFichaAdmin(jogador, args)
    end
end

function smbPedFichaMinuto()
    local agora = {}
    for _, jogador in ipairs(smbPedFichaJogadores()) do
        local chave = smbPedFichaChave(jogador)
        local minutos = (SMB_PED_FICHA_VISTOS[chave] or 0) + 1
        agora[chave] = minutos
        if minutos == SMB_PED_FICHA_ESPERA_ENTRADA then smbPedFichaReafirmar(jogador, "entrada") end
    end
    SMB_PED_FICHA_VISTOS = agora
end

function smbPedFichaDezMinutos()
    for _, jogador in ipairs(smbPedFichaJogadores()) do
        smbPedFichaReafirmar(jogador, "dez_minutos")
    end
end

Events.OnClientCommand.Add(smbPedFichaAoComando)
Events.EveryOneMinute.Add(smbPedFichaMinuto)
Events.EveryTenMinutes.Add(smbPedFichaDezMinutos)
