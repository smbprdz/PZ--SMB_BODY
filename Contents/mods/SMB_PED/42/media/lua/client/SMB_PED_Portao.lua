--        __     __
-- _|_   (_ ||\/|__) /\ _ _ _ _|   _
--  |    __)||  |__)/--|_| (_(_||_|/_
--                     |

local SMB_PED_PORTAO_MOD = "SMB_PED" -- Mod do produto: o portao so liga a parte Java quando ele esta ativo; no menu principal sem ele e na desconexao desliga.
local SMB_PED_PORTAO_DADOS_DO_SERVIDOR = "SMB_PEDServerJava" -- ModData global que o servidor preenche dizendo se a parte Java dele rodou.
local SMB_PED_PORTAO_LARGURA = 520 -- Largura da janela de aviso em pixels.
local SMB_PED_PORTAO_ALTURA = 220 -- Altura da janela de aviso da parte Java parada.
local SMB_PED_PORTAO_ALTURA_HOSPEDAR = 170 -- Altura do aviso curto do botao Hospedar.
local SMB_PED_PORTAO_ATRASO_FALA_MS = 3000 -- Espera para a fala nao sair atras da tela de carregamento.
local SMB_PED_PORTAO_CONFERIR_MS = 2000 -- Intervalo entre perguntas ao Java se os @Patch estao agindo.
local SMB_PED_PORTAO_AVISO_MOSTRADO = false -- A janela da parte Java parada aparece uma vez por ciclo do Lua.
local SMB_PED_PORTAO_FALA_DITA = false -- A fala da parte Java parada sai uma vez por ciclo do Lua.
local SMB_PED_PORTAO_FALA_EM = nil -- Hora em que a fala vence, depois de o mundo rodar de verdade.
local SMB_PED_PORTAO_HOSPEDAR_MOSTRADO = false -- O aviso do botao Hospedar aparece uma vez por ciclo do Lua.
local SMB_PED_PORTAO_HOSPEDAR_PENDENTE = false -- O servidor sem a parte Java: o aviso espera o jogador no mundo.
local SMB_PED_PORTAO_CONFERIR_EM = nil -- Proxima pergunta ao Java sobre os @Patch.
local SMB_PED_PORTAO_CONFERIDO = false -- A conferencia termina quando o Java responde que agem ou que pararam.

local function smbPedPortaoContem(lista, id)
    return lista:contains(id)
end

local function smbPedPortaoModAtivo()
    if type(getActivatedMods) ~= "function" then
        return false
    end
    local leu, lista = pcall(getActivatedMods)
    if not leu or lista == nil then
        return false
    end
    local chamou, contem = pcall(smbPedPortaoContem, lista, SMB_PED_PORTAO_MOD)
    return chamou and contem == true
end

local function smbPedPortaoAplicar(ligar, origem)
    if ligar == true and not smbPedPortaoModAtivo() then
        return false
    end
    if type(smbPedJavaLigar) ~= "function" then
        print("[SMB BODY] portao: sem a parte Java pelo ZombieBuddy (" .. origem .. ")")
        return false
    end
    local aceito, atual = pcall(smbPedJavaLigar, ligar == true, origem)
    if not aceito then
        print("[SMB BODY] portao: a parte Java falhou (" .. origem .. "): " .. tostring(atual))
        return false
    end
    if atual ~= true then
        print("[SMB BODY] portao: a parte Java recusou (" .. origem .. ")")
        return false
    end
    return true
end

local function smbPedPortaoProblema()
    if type(smbPedJavaEstado) ~= "function" then
        return getText("UI_SMB_PED_JavaOff_Missing")
    end
    local aceito, bruto = pcall(smbPedJavaEstado)
    if not aceito then
        return getText("UI_SMB_PED_JavaOff_Missing")
    end
    bruto = tostring(bruto)
    if bruto:match('"status"%s*:%s*"([^"]+)"') ~= "ready" then
        return getText("UI_SMB_PED_JavaOff_Stopped", tostring(bruto:match('"reason"%s*:%s*"([^"]*)"')))
    end
    return nil
end

local function smbPedPortaoJanela(texto, altura)
    local largura = SMB_PED_PORTAO_LARGURA
    local janela = ISModalRichText:new(
        getCore():getScreenWidth() / 2 - largura / 2,
        getCore():getScreenHeight() / 2 - altura / 2,
        largura, altura, texto, false, nil, nil, nil, nil)
    janela:initialise()
    janela:addToUIManager()
    janela:setAlwaysOnTop(true)
end

local function smbPedPortaoAvisoParado()
    if SMB_PED_PORTAO_AVISO_MOSTRADO or ISModalRichText == nil or not smbPedPortaoModAtivo() then
        return false
    end
    local problema = smbPedPortaoProblema()
    if problema == nil then
        return false
    end
    SMB_PED_PORTAO_AVISO_MOSTRADO = true
    smbPedPortaoJanela(" <SIZE:medium> SMB BODY <LINE> <SIZE:small> <LINE> " .. getText("UI_SMB_PED_JavaOff_Title")
        .. " <LINE> <LINE> " .. problema, SMB_PED_PORTAO_ALTURA)
    print("[SMB BODY] aviso da parte Java parada na tela: " .. problema)
    return true
end

local function smbPedPortaoJogoDoHospedar()
    return type(isClient) == "function" and isClient() and type(isCoopHost) == "function" and isCoopHost()
end

local function smbPedPortaoAvisoHospedar()
    if SMB_PED_PORTAO_HOSPEDAR_MOSTRADO or ISModalRichText == nil then
        return false
    end
    SMB_PED_PORTAO_HOSPEDAR_MOSTRADO = true
    smbPedPortaoJanela(" <SIZE:medium> SMB BODY <LINE> <SIZE:small> <LINE> " .. getText("UI_SMB_PED_HostNotSupported"),
        SMB_PED_PORTAO_ALTURA_HOSPEDAR)
    print("[SMB BODY] aviso do botao Hospedar na tela: o servidor nao tem a parte Java do SMB BODY")
    return true
end

local function smbPedPortaoDadosDoServidor(chave, dados)
    if chave ~= SMB_PED_PORTAO_DADOS_DO_SERVIDOR or not smbPedPortaoJogoDoHospedar() then
        return
    end
    if type(dados) == "table" and dados.ready == true then
        return
    end
    print("[SMB BODY] o servidor deste jogo nao tem a parte Java do SMB BODY")
    SMB_PED_PORTAO_HOSPEDAR_PENDENTE = true
end

local function smbPedPortaoConferir()
    if SMB_PED_PORTAO_CONFERIDO or type(smbPedJavaConferir) ~= "function" then
        return
    end
    local agora = getTimestampMs()
    if SMB_PED_PORTAO_CONFERIR_EM ~= nil and agora < SMB_PED_PORTAO_CONFERIR_EM then
        return
    end
    SMB_PED_PORTAO_CONFERIR_EM = agora + SMB_PED_PORTAO_CONFERIR_MS
    local aceito, resultado = pcall(smbPedJavaConferir)
    resultado = tostring(resultado)
    if aceito and resultado == "esperando" then
        return
    end
    SMB_PED_PORTAO_CONFERIDO = true
    if aceito and resultado == "ok" then
        print("[SMB BODY] os @Patch do ZombieBuddy estao agindo")
        return
    end
    if not resultado:find("encaixe_sem_efeito", 1, true) then
        return
    end
    print("[SMB BODY] os @Patch do ZombieBuddy pararam: " .. resultado)
    local mostrou, detalhe = pcall(smbPedPortaoAvisoParado)
    if not mostrou then
        print("[SMB BODY] falha no aviso da parte Java parada: " .. tostring(detalhe))
    end
end

local function smbPedPortaoNoJogador(jogador)
    if SMB_PED_PORTAO_FALA_EM == nil or type(getTimestampMs) ~= "function" or getTimestampMs() < SMB_PED_PORTAO_FALA_EM then
        return
    end
    smbPedPortaoConferir()
    if not SMB_PED_PORTAO_FALA_DITA then
        SMB_PED_PORTAO_FALA_DITA = true
        local problema = smbPedPortaoProblema()
        if problema ~= nil and smbPedPortaoModAtivo() and jogador ~= nil and jogador.Say ~= nil then
            jogador:Say(getText("UI_SMB_PED_JavaOff_Say"))
            print("[SMB BODY] fala da parte Java parada no mundo: " .. problema)
        end
    end
    if SMB_PED_PORTAO_HOSPEDAR_PENDENTE then
        SMB_PED_PORTAO_HOSPEDAR_PENDENTE = false
        local mostrou, detalhe = pcall(smbPedPortaoAvisoHospedar)
        if not mostrou then
            print("[SMB BODY] falha no aviso do botao Hospedar: " .. tostring(detalhe))
        end
    end
end

local function smbPedPortaoNoBoot()
    smbPedPortaoAplicar(true, "SMB_PED-game-boot")
end

local function smbPedPortaoNoMenu()
    smbPedPortaoAplicar(smbPedPortaoModAtivo(), "SMB_PED-main-menu")
    local mostrou, detalhe = pcall(smbPedPortaoAvisoParado)
    if not mostrou then
        print("[SMB BODY] falha no aviso da parte Java parada: " .. tostring(detalhe))
    end
end

local function smbPedPortaoNoJogo()
    smbPedPortaoAplicar(true, "SMB_PED-game-start")
    if not SMB_PED_PORTAO_FALA_DITA and type(getTimestampMs) == "function" then
        SMB_PED_PORTAO_FALA_EM = getTimestampMs() + SMB_PED_PORTAO_ATRASO_FALA_MS
    end
    if smbPedPortaoJogoDoHospedar() and type(ModData) == "table" and type(ModData.request) == "function" then
        ModData.request(SMB_PED_PORTAO_DADOS_DO_SERVIDOR)
    end
end

local function smbPedPortaoNaSaida()
    smbPedPortaoAplicar(false, "SMB_PED-disconnect")
end

Events.OnGameStart.Add(smbPedPortaoNoJogo)
if Events.OnGameBoot ~= nil then
    Events.OnGameBoot.Add(smbPedPortaoNoBoot)
end
if Events.OnMainMenuEnter ~= nil then
    Events.OnMainMenuEnter.Add(smbPedPortaoNoMenu)
end
if Events.OnDisconnect ~= nil then
    Events.OnDisconnect.Add(smbPedPortaoNaSaida)
end
if Events.OnPlayerUpdate ~= nil then
    Events.OnPlayerUpdate.Add(smbPedPortaoNoJogador)
end
if Events.OnReceiveGlobalModData ~= nil then
    Events.OnReceiveGlobalModData.Add(smbPedPortaoDadosDoServidor)
end
