--        __     __
-- _|_   (_ ||\/|__) /\ _ _ _ _|   _
--  |    __)||  |__)/--|_| (_(_||_|/_
--                     |

local SMB_PED_MODULO = "SMBPED" -- Modulo dos comandos de rede do fisico do jogador.
local SMB_PED_PEDIDO_MS = 5000 -- Intervalo minimo entre dois pedidos da tabela pelo mesmo jogador.
local SMB_PED_ESPERA_TIQUES = 30 -- Tiques dentro do mundo antes de o cliente pedir a tabela de fichas.
local SMB_PED_INTERVALO_MS = 2000 -- Tempo real entre duas leituras de peso e Forca no servidor ou no solo.
local SMB_PED_REDE = {tiques = 0, pedidos = {}, lido = 0} -- Estado da rede: tiques do cliente, hora do ultimo pedido por jogador e hora da ultima leitura.

function smbPedPublicar(jogador)
    if smbPedAtualizar == nil then return end
    local altura = smbPedFichaEscala and smbPedFichaEscala(jogador)
    local ficha
    if altura ~= nil and smbPedAtualizarAltura ~= nil then
        ficha = smbPedAtualizarAltura(jogador, altura)
    else
        ficha = smbPedAtualizar(jogador)
    end
    if ficha and isServer() then
        sendServerCommand(SMB_PED_MODULO, "f", {id = jogador:getOnlineID(), f = ficha})
    end
end

function smbPedTique()
    if isClient() then
        Events.OnTick.Remove(smbPedTique)
        return
    end
    local agora = getTimestampMs()
    if agora - SMB_PED_REDE.lido < SMB_PED_INTERVALO_MS then return end
    SMB_PED_REDE.lido = agora
    if isServer() then
        local lista = getOnlinePlayers()
        for i = 0, lista:size() - 1 do
            smbPedPublicar(lista:get(i))
        end
        return
    end
    for i = 0, getNumActivePlayers() - 1 do
        local jogador = getSpecificPlayer(i)
        if jogador ~= nil then smbPedPublicar(jogador) end
    end
end

function smbPedAoComandoDoCliente(modulo, comando, jogador, args)
    if modulo ~= SMB_PED_MODULO or comando ~= "tudo" or jogador == nil then return end
    if smbPedFichaDe == nil then return end
    local agora = getTimestampMs()
    local id = jogador:getOnlineID()
    if SMB_PED_REDE.pedidos[id] ~= nil and agora - SMB_PED_REDE.pedidos[id] < SMB_PED_PEDIDO_MS then return end
    SMB_PED_REDE.pedidos[id] = agora
    local fichas, total = {}, 0
    local lista = getOnlinePlayers()
    for i = 0, lista:size() - 1 do
        local outro = lista:get(i)
        local ficha = smbPedFichaDe(outro)
        if ficha then
            fichas[total + 1] = outro:getOnlineID()
            fichas[total + 2] = ficha
            total = total + 2
        end
    end
    sendServerCommand(jogador, SMB_PED_MODULO, "t", {n = total, l = fichas})
end

function smbPedAoComandoDoServidor(modulo, comando, args)
    if smbPedReceber == nil then return end
    if modulo ~= SMB_PED_MODULO or args == nil then return end
    if comando == "f" then
        smbPedReceber(args.id, args.f)
    elseif comando == "t" and args.l ~= nil and args.n ~= nil then
        for i = 1, args.n - 1, 2 do
            smbPedReceber(args.l[i], args.l[i + 1])
        end
    end
end

function smbPedPedirTudo()
    if not isClient() then
        Events.OnTick.Remove(smbPedPedirTudo)
        return
    end
    local jogador = getPlayer()
    if jogador == nil then return end
    SMB_PED_REDE.tiques = SMB_PED_REDE.tiques + 1
    if SMB_PED_REDE.tiques < SMB_PED_ESPERA_TIQUES then return end
    Events.OnTick.Remove(smbPedPedirTudo)
    sendClientCommand(jogador, SMB_PED_MODULO, "tudo", {})
end

Events.OnTick.Add(smbPedTique)
Events.OnClientCommand.Add(smbPedAoComandoDoCliente)
Events.OnServerCommand.Add(smbPedAoComandoDoServidor)
Events.OnTick.Add(smbPedPedirTudo)
