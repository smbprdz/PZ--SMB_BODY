--        __     __
-- _|_   (_ ||\/|__) /\ _ _ _ _|   _
--  |    __)||  |__)/--|_| (_(_||_|/_
--                     |

local SMB_PED_ROSTO_MODULO = "SMBPED" -- Modulo dos comandos de rede do rosto.
local SMB_PED_ROSTO_COMANDO = "atuacao" -- Comando de rede da atuacao: so o codigo e o tempo dela.
local SMB_PED_ROSTO_ATUACOES = 7 -- Atuacoes do rosto vivo v1, codigo 0 a 6.
local SMB_PED_ROSTO_ALCANCE = 60 -- Distancia em quadrados ate onde o servidor repassa a atuacao; mais longe o rosto nao le.
local SMB_PED_ROSTO_DECORRIDO_MAX = 86400 -- Tempo maximo aceito numa atuacao, em segundos.
SMB_PED_ROSTO_REPASSES = 0 -- Quantas atuacoes o servidor repassou (lido pela sonda).

function smbPedRostoDoCliente(modulo, comando, jogador, args)
    if modulo ~= SMB_PED_ROSTO_MODULO or comando ~= SMB_PED_ROSTO_COMANDO or args == nil or jogador == nil then
        return
    end
    local c, t = tonumber(args.c), tonumber(args.t)
    if c == nil or t == nil or c ~= math.floor(c) or c < 0 or c >= SMB_PED_ROSTO_ATUACOES or t < 0 or t > SMB_PED_ROSTO_DECORRIDO_MAX then
        return
    end
    local lista = getOnlinePlayers()
    if lista == nil then
        return
    end
    local x, y = jogador:getX(), jogador:getY()
    for i = 0, lista:size() - 1 do
        local outro = lista:get(i)
        if outro ~= nil and outro ~= jogador then
            local dx, dy = outro:getX() - x, outro:getY() - y
            if dx * dx + dy * dy <= SMB_PED_ROSTO_ALCANCE * SMB_PED_ROSTO_ALCANCE then
                sendServerCommand(outro, SMB_PED_ROSTO_MODULO, SMB_PED_ROSTO_COMANDO, {id = jogador:getOnlineID(), c = c, t = t})
                SMB_PED_ROSTO_REPASSES = SMB_PED_ROSTO_REPASSES + 1
            end
        end
    end
end

Events.OnClientCommand.Add(smbPedRostoDoCliente)
