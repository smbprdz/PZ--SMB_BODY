--        __     __
-- _|_   (_ ||\/|__) /\ _ _ _ _|   _
--  |    __)||  |__)/--|_| (_(_||_|/_
--                     |

local SMB_PED_CABECA_VIEWPOINT = "Viewpoint" -- Mod ID da camera 3D; o remendo da cabeca na primeira pessoa so vale com ele ativo.
local SMB_PED_CABECA_CONFERIDA = false -- A conferencia do remendo roda uma vez por sessao do jogo.

function smbPedCabecaContem(lista, id)
    return lista:contains(id)
end

function smbPedCabecaViewpointAtivo()
    if type(getActivatedMods) ~= "function" then return false end
    local leu, lista = pcall(getActivatedMods)
    if not leu or lista == nil then return false end
    local chamou, contem = pcall(smbPedCabecaContem, lista, SMB_PED_CABECA_VIEWPOINT)
    return chamou and contem == true
end

function smbPedCabecaConferir()
    if SMB_PED_CABECA_CONFERIDA or type(smbPedCabecaPrimeiraPessoa) ~= "function" then return end
    SMB_PED_CABECA_CONFERIDA = true
    pcall(smbPedCabecaPrimeiraPessoa, smbPedCabecaViewpointAtivo())
end

Events.OnGameStart.Add(smbPedCabecaConferir)
