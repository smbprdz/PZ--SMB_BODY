--        __     __
-- _|_   (_ ||\/|__) /\ _ _ _ _|   _
--  |    __)||  |__)/--|_| (_(_||_|/_
--                     |

require "ISUI/ISEmoteRadialMenu"
require "TimedActions/ISEatFoodAction"

local SMB_PED_EMOCOES_CATEGORIA = "smbpedemocoes" -- Chave da categoria das emocoes no menu radial de emotes do jogo.
local SMB_PED_EMOCOES_PREFIXO = "smbped_" -- Prefixo da chave de cada emocao no menu, para nao colidir com os emotes do jogo.
local SMB_PED_EMOCOES = {"alegria", "tristeza", "raiva", "medo_contido", "nojo", "surpresa", "alivio", "desconfianca"} -- As 8 emocoes do menu de interpretacao, com o nome que o Java do rosto conhece.
local SMB_PED_EMOCOES_ICONE_MENU = "media/ui/Moodles/64/Mood_Happy.png" -- Icone vanilla da categoria no menu radial.
local SMB_PED_EMOCOES_ICONES = {alegria = "media/ui/Moodles/64/Mood_Happy.png", tristeza = "media/ui/Moodles/64/Mood_Sad.png", raiva = "media/ui/Moodles/64/Mood_Angry.png", medo_contido = "media/ui/Moodles/64/Mood_Scared.png", nojo = "media/ui/Moodles/64/Mood_Nauseous.png", surpresa = "media/ui/Moodles/64/Mood_Panicked.png", alivio = "media/ui/emotes/yes.png", desconfianca = "media/ui/Moodles/64/Mood_Bored.png"} -- Icone vanilla de cada emocao (moodles e emotes do jogo).
local SMB_PED_EMOCOES_VIGIA_MS = 250 -- Intervalo da vigia dos gatilhos de fora (curativo, porta, outros jogadores, zumbi sem ser visto).
local SMB_PED_EMOCOES_LOCAIS = 3 -- Maior indice de jogador local (tela dividida vai de 0 a 3).
SMB_PED_EMOCOES_VANILLA = SMB_PED_EMOCOES_VANILLA or {init = ISEmoteRadialMenu.init, emote = ISEmoteRadialMenu.emote, comer = ISEatFoodAction.start} -- Funcoes vanilla guardadas uma vez so (recarregar o arquivo nao embrulha o embrulho).
SMB_PED_EMOCOES_ESTADO = {vigiaMs = 0, escolhidas = 0, nojosDeComida = 0, ultima = nil} -- Ultima vigia, emocoes escolhidas no menu, nojos de comida estragada e a ultima escolhida (lidos pela sonda).

function smbPedEmocoesChave(nome)
    return SMB_PED_EMOCOES_PREFIXO .. nome
end

function smbPedEmocoesNoMenu()
    if ISEmoteRadialMenu.defaultMenu == nil or ISEmoteRadialMenu.icons == nil then
        return
    end
    local itens = {}
    for _, nome in ipairs(SMB_PED_EMOCOES) do
        itens[smbPedEmocoesChave(nome)] = getText("UI_SMB_PED_Emocao_" .. nome)
        ISEmoteRadialMenu.icons[smbPedEmocoesChave(nome)] = getTexture(SMB_PED_EMOCOES_ICONES[nome])
    end
    ISEmoteRadialMenu.defaultMenu[SMB_PED_EMOCOES_CATEGORIA] = {name = getText("UI_SMB_PED_Emocoes"), subMenu = itens}
    ISEmoteRadialMenu.icons[SMB_PED_EMOCOES_CATEGORIA] = getTexture(SMB_PED_EMOCOES_ICONE_MENU)
end

function smbPedEmocoesIniciarMenu(menu)
    SMB_PED_EMOCOES_VANILLA.init(menu)
    smbPedEmocoesNoMenu()
end

function smbPedEmocoesNome(chave)
    if type(chave) ~= "string" or string.sub(chave, 1, #SMB_PED_EMOCOES_PREFIXO) ~= SMB_PED_EMOCOES_PREFIXO then
        return nil
    end
    local nome = string.sub(chave, #SMB_PED_EMOCOES_PREFIXO + 1)
    for _, emocao in ipairs(SMB_PED_EMOCOES) do
        if emocao == nome then
            return nome
        end
    end
    return nil
end

function smbPedEmocoesEscolher(menu, chave)
    local nome = smbPedEmocoesNome(chave)
    if nome == nil then
        return SMB_PED_EMOCOES_VANILLA.emote(menu, chave)
    end
    if type(smbPedRostoInterpretar) == "function" and smbPedRostoInterpretar(menu.character, nome) then
        SMB_PED_EMOCOES_ESTADO.escolhidas = SMB_PED_EMOCOES_ESTADO.escolhidas + 1
        SMB_PED_EMOCOES_ESTADO.ultima = nome
    end
    menu.character:setJoypadIgnoreAimUntilCentered(true)
end

function smbPedEmocoesComeu(acao)
    local jogador = acao.character
    local comida = acao.item
    if jogador == nil or comida == nil or not jogador:isLocalPlayer() or not instanceof(comida, "Food") or not comida:isRotten() then
        return
    end
    if type(smbPedRostoReagir) == "function" and smbPedRostoReagir(jogador, "nojo") then
        SMB_PED_EMOCOES_ESTADO.nojosDeComida = SMB_PED_EMOCOES_ESTADO.nojosDeComida + 1
    end
end

function smbPedEmocoesComer(acao)
    SMB_PED_EMOCOES_VANILLA.comer(acao)
    smbPedEmocoesComeu(acao)
end

function smbPedEmocoesTique()
    local agora = getTimestampMs()
    if agora - SMB_PED_EMOCOES_ESTADO.vigiaMs < SMB_PED_EMOCOES_VIGIA_MS or type(smbPedRostoVigiar) ~= "function" then
        return
    end
    SMB_PED_EMOCOES_ESTADO.vigiaMs = agora
    for i = 0, SMB_PED_EMOCOES_LOCAIS do
        local jogador = getSpecificPlayer(i)
        if jogador ~= nil and not jogador:isDead() then
            smbPedRostoVigiar(jogador)
        end
    end
end

function ISEmoteRadialMenu:init()
    smbPedEmocoesIniciarMenu(self)
end

function ISEmoteRadialMenu:emote(emote)
    return smbPedEmocoesEscolher(self, emote)
end

function ISEatFoodAction:start()
    smbPedEmocoesComer(self)
end

Events.OnTick.Add(smbPedEmocoesTique)
