--        __     __
-- _|_   (_ ||\/|__) /\ _ _ _ _|   _
--  |    __)||  |__)/--|_| (_(_||_|/_
--                     |

require "ISUI/ISMakeUpUI"

local SMB_PED_JANELA_CAMERA = 25 -- Meia altura da camera do avatar de frente no zoom 0 (UI3DModel: 25 menos o zoom).
local SMB_PED_JANELA_KATE = 0.94 -- Mesmo valor de PedRegua.ALTURA_KATE: o corpo feminino do BODY tem 0,94 da altura da ficha.
local SMB_PED_JANELA_VANILLA = ISMakeUpUI.displayBodyPart -- Enquadramento do jogo, aplicado antes da compensacao pela altura.

function smbPedJanelaEscala(personagem)
    if type(smbPedFaixa) ~= "function" or personagem == nil then return 1 end
    local ok, faixa = pcall(smbPedFaixa, personagem)
    if not ok or faixa == nil then return 1 end
    local texto = tostring(faixa)
    local altura = tonumber(string.match(texto, "altura=([%d%.]+)"))
    if altura == nil or altura <= 0 then return 1 end
    if string.match(texto, "mulher=(%d)") == "1" then altura = altura * SMB_PED_JANELA_KATE end
    return altura
end

function smbPedJanelaEnquadrar(janela, cat)
    SMB_PED_JANELA_VANILLA(janela, cat)
    if cat == nil or janela.avatarPanel == nil then return end
    local escala = smbPedJanelaEscala(janela.character)
    if escala == 1 then return end
    if cat.avatarZoom then janela.avatarPanel:setZoom(SMB_PED_JANELA_CAMERA - escala * (SMB_PED_JANELA_CAMERA - cat.avatarZoom)) end
    if cat.avatarYOffset then janela.avatarPanel:setYOffset(cat.avatarYOffset * escala) end
    if cat.avatarXOffset then janela.avatarPanel:setXOffset(cat.avatarXOffset * escala) end
end

ISMakeUpUI.displayBodyPart = smbPedJanelaEnquadrar
