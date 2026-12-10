--        __     __
-- _|_   (_ ||\/|__) /\ _ _ _ _|   _
--  |    __)||  |__)/--|_| (_(_||_|/_
--                     |

local SMB_PED_PORTAO_SERVIDOR_MOD = "SMB_PED" -- Mod do produto: o portao do servidor so liga a parte Java quando ele esta ativo.
local SMB_PED_PORTAO_SERVIDOR_DADOS = "SMB_PEDServerJava" -- ModData global que diz aos clientes se a parte Java roda neste servidor.

local function smbPedPortaoServidorContem(lista, id)
    return lista:contains(id)
end

local function smbPedPortaoServidorModAtivo()
    if type(getActivatedMods) ~= "function" then
        return false
    end
    local leu, lista = pcall(getActivatedMods)
    if not leu or lista == nil then
        return false
    end
    local chamou, contem = pcall(smbPedPortaoServidorContem, lista, SMB_PED_PORTAO_SERVIDOR_MOD)
    return chamou and contem == true
end

local function smbPedPortaoServidorLigar()
    if not smbPedPortaoServidorModAtivo() then
        return false
    end
    if type(smbPedJavaLigar) ~= "function" then
        print("[SMB BODY] portao do servidor: sem a parte Java pelo ZombieBuddy")
        return false
    end
    local aceito, atual = pcall(smbPedJavaLigar, true, "SMB_PED-server")
    if not aceito then
        print("[SMB BODY] portao do servidor: a parte Java falhou: " .. tostring(atual))
        return false
    end
    if atual ~= true then
        print("[SMB BODY] portao do servidor: a parte Java recusou")
        return false
    end
    if type(smbPedJavaConferir) == "function" then
        local conferiu, resultado = pcall(smbPedJavaConferir)
        print("[SMB BODY] conferencia dos @Patch no servidor: " .. tostring(resultado))
        if conferiu and tostring(resultado):find("parado", 1, true) == 1 then
            return false
        end
    end
    return true
end

local function smbPedPortaoServidorPublicar(pronto)
    if type(ModData) ~= "table" or type(ModData.getOrCreate) ~= "function" then
        return
    end
    local dados = ModData.getOrCreate(SMB_PED_PORTAO_SERVIDOR_DADOS)
    dados.ready = pronto == true
end

local function smbPedPortaoServidorNoInicio()
    smbPedPortaoServidorPublicar(smbPedPortaoServidorLigar())
end

Events.OnServerStarted.Add(smbPedPortaoServidorNoInicio)
