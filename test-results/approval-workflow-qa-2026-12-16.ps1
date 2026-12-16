$ErrorActionPreference = 'Stop'
$Base = 'http://127.0.0.1:8080/api'
$ReportPath = Join-Path $PSScriptRoot 'approval-workflow-qa-2026-12-16.json'
$Results = [System.Collections.Generic.List[object]]::new()

function Invoke-Api($Method, $Path, $Body, $Actor = 'demo.applicant') {
    $h = @{ 'X-User-Id' = $Actor }
    if ($null -eq $Body) {
        try { return Invoke-RestMethod -Uri ($Base + $Path) -Method $Method -Headers $h }
        catch {
            $detail = $_.Exception.Message
            if ($_.ErrorDetails.Message) { $detail += " BODY=$($_.ErrorDetails.Message)" }
            if ($_.Exception.Response) { $reader = [IO.StreamReader]::new($_.Exception.Response.GetResponseStream()); $text = $reader.ReadToEnd(); if ($text) { $detail += " BODY=$text" } }
            throw $detail
        }
    }
    $json = ConvertTo-Json -InputObject $Body -Depth 30 -Compress
    try { return Invoke-RestMethod -Uri ($Base + $Path) -Method $Method -Headers $h -ContentType 'application/json; charset=utf-8' -Body ([Text.Encoding]::UTF8.GetBytes($json)) }
    catch {
        $detail = $_.Exception.Message
        if ($_.ErrorDetails.Message) { $detail += " BODY=$($_.ErrorDetails.Message)" }
        if ($_.Exception.Response) { $reader = [IO.StreamReader]::new($_.Exception.Response.GetResponseStream()); $text = $reader.ReadToEnd(); if ($text) { $detail += " BODY=$text" } }
        throw $detail
    }
}
function Get-FormNodes($Items) {
    foreach ($n in $Items) { if ($n.kind -eq 'form' -and $n.enabled) { $n }; if ($n.children) { Get-FormNodes $n.children } }
}
function Repair-ApiText([string]$Value) {
    if ([string]::IsNullOrEmpty($Value)) { return $Value }
    $chars = $Value.ToCharArray()
    $hasUtf8Bytes = $false
    foreach ($ch in $chars) { if ([int][char]$ch -gt 127 -and [int][char]$ch -le 255) { $hasUtf8Bytes = $true } }
    if ($hasUtf8Bytes) { return [Text.Encoding]::UTF8.GetString([Text.Encoding]::GetEncoding(28591).GetBytes($Value)) }
    return $Value
}
function Get-TestMapping($Node) {
    $maps = @($Node.accountMappings)
    if ($maps.Count -eq 0 -or $null -eq $maps[0]) { return $null }
    return $maps[0]
}
function Get-TestDepartment($Mapping, $AccountSetCode) {
    $rows = @($script:Departments | Where-Object { $_.accountSetCode -eq $AccountSetCode })
    if ($rows.Count -eq 0) { return $null }
    $category = if ($Mapping) { Repair-ApiText ([string]$Mapping.departmentFeeCategory) } else { '' }
    if ($category) {
        $match = @($rows | Where-Object { (Repair-ApiText ([string]$_.category)) -eq $category } | Select-Object -First 1)
        if ($match.Count -gt 0) { return $match[0] }
        $blank = @($rows | Where-Object { [string]::IsNullOrWhiteSpace([string]$_.category) } | Select-Object -First 1)
        if ($blank.Count -gt 0) { return $blank[0] }
    }
    return $rows[0]
}
function Build-FormData($Form, $FormId, $Index) {
    $d = [ordered]@{ summary = "QA-20261216-$FormId-$('{0:D2}' -f $Index)"; amount = 10000; department = 'QA_DEPARTMENT' }
    $fields = @(); if ($Form.form.schema.fields) { $fields += @($Form.form.schema.fields) }
    foreach ($g in $Form.form.groups) { $fields += @($g.fields) }
    foreach ($f in $fields) {
        $key = [string]$f.key; if ([string]::IsNullOrWhiteSpace($key)) { continue }
        switch ([string]$f.type) {
            'select' {
                if ($key -eq 'sourcePreapprovalId') { continue }
                if ($null -ne $f.options -and @($f.options).Count -gt 0) { $d[$key] = Repair-ApiText ([string]$f.options[0]) }
                elseif ($f.required) { $d[$key] = 'QA_OPTION' }
            }
            'amount' { $d[$key] = 10000 }
            'number' { $d[$key] = 10 }
            'date' { $d[$key] = '2026-12-16' }
            default { $d[$key] = 'QA' }
        }
    }
    $d.summary = "QA-$FormId-$Index"
    if ($FormId -eq 'rent-preapproval') {
        $d.lessor = "QA_Lessor_$Index"; $d.landlordBankAccount = ('622200000000{0:D4}' -f $Index)
        $d.contractNo = "QA-LEASE-20261216-$('{0:D2}' -f $Index)"; $d.rentAddress = "QA_Test_Store_Address_$Index"
        $d.rentArea = 100; $d.monthlyRent = 5000; $d.deposit = 5000; $d.monthlyPropertyFee = 100; $d.unitRent = 50
    }
    return $d
}
function Approve-Document($Type, $Id) {
    for ($j = 0; $j -lt 20; $j++) {
        $tracking = (Invoke-Api GET "/documents/$Type/$Id/flow-tracking" $null).data
        $pending = @($tracking.pendingTasks)
        if ($pending.Count -eq 0) { if ($tracking.instanceStatus -eq 'COMPLETED') { return $tracking.document.status }; throw "No pending task; instance=$($tracking.instanceStatus); document=$($tracking.document.status)" }
        foreach ($task in $pending) {
            $body = @{ taskId = $task.taskId; actionCode = 'APPROVE'; opinion = 'QA workflow test approved at assigned step' }
            [void](Invoke-Api POST "/approvals/$Type/$Id/actions" $body ([string]$task.assignedUserId))
        }
    }
    throw 'Approval did not finish after 20 iterations'
}
function Add-TestDocument($Type, $Node, $Index, $PreapprovalNo = '') {
    $stage = 'load-form'
    $id = ''; $documentNo = ''
    try {
    $form = (Invoke-Api GET "/config/application/forms/$($Node.id)" $null).data
    $formData = Build-FormData $form $Node.id $Index
    if ($PreapprovalNo) { $formData.sourcePreapprovalId = $PreapprovalNo }
    $mapping = Get-TestMapping $Node
    $accountSetCode = if ($mapping) { [string]$mapping.accountSetCode } else { 'SET-01' }
    $department = Get-TestDepartment $mapping $accountSetCode
    if ($department) { $formData.department = Repair-ApiText ([string]$department.name) }
    $body = @{ formId = $Node.id; businessTypeId = $Node.id; formVersionId = [long]$form.form.formVersionId; accountSetCode = $accountSetCode; summary = [string]$formData.summary; formData = $formData }
    $stage = 'create-document'
    $candidate = @($script:existingByType[$Type] | Where-Object { $_.formId -eq $Node.id -and $_.summary -eq [string]$formData.summary -and $_.status -eq 'DRAFT' } | Select-Object -First 1)
    if ($candidate.Count -gt 0) { $created = $candidate[0]; $id = [string]$created.id; $documentNo = [string]$created.documentNo }
    else { $created = (Invoke-Api POST "/documents/$Type" $body).data; $id = [string]$created.id; $documentNo = [string]$created.documentNo }
    if ($Node.other.needInvoice) {
        $stage = 'verify-invoice'
        $feeType = if ($mapping) { Repair-ApiText ([string]$mapping.feeType) } else { 'QA_TEST_FEE' }
        $invoice = @{ invoiceType = '02'; invoiceCode = '91420100QA'; invoiceNo = "QA$($id.Replace('-', '').Substring(0,18))"; taxRate = '6%'; invoiceDate = '2026-12-15'; amount = 1000; taxAmount = 60; netAmount = 0 }
        $verified = (Invoke-Api POST '/finance/invoices/verify-one' @{ documentType = $Type; documentId = $id; invoice = $invoice }).data
        if (-not $verified.valid) { throw "Invoice verification failed: $($verified.message)" }
        $formData.expenseItems = @(@{ feeType = $feeType; description = 'QA workflow test'; amount = 1000; invoiceType = $invoice.invoiceType; invoiceCode = $invoice.invoiceCode; invoiceNo = $invoice.invoiceNo; taxRate = $invoice.taxRate; invoiceDate = $invoice.invoiceDate; taxAmount = 60; netAmount = 0 })
        if ($formData.Contains('amount')) { $formData.Remove('amount') }
        $body.formData = $formData
        $stage = 'update-invoice-lines'
        [void](Invoke-Api PUT "/documents/$Type/$id" $body)
    } elseif ($candidate.Count -gt 0) {
        $stage = 'update-document'
        [void](Invoke-Api PUT "/documents/$Type/$id" $body)
    }
    $stage = 'submit-document'
    [void](Invoke-Api POST "/documents/$Type/$id/submit" $null)
    $stage = 'approve-workflow'
    $finalStatus = Approve-Document $Type $id
    return [pscustomobject]@{ type = $Type; formId = $Node.id; documentNo = $created.documentNo; documentId = $id; status = $finalStatus; result = 'PASS'; message = 'Submitted and approved through assigned tasks' }
    } catch { throw "$stage :: docNo=$documentNo id=$id :: $($_.Exception.Message)" }
}
$catalog = (Invoke-Api GET '/config/catalog/active' $null).data
$accounts = (Invoke-Api GET '/settings/accounts' $null).data
$script:Departments = @(); foreach ($acct in $accounts) { foreach ($dep in $acct.departments) { $script:Departments += [pscustomobject]@{ accountSetCode=[string]$acct.code; name=[string]$dep.name; category=[string]$dep.category } } }
$nodes = @(Get-FormNodes $catalog | Sort-Object @{ Expression = { if ($_.family -eq 'PREAPPROVAL') { 0 } elseif ($_.family -eq 'ADVANCE') { 1 } elseif ($_.family -eq 'LOAN') { 2 } else { 3 } } })
$existingByType = @{}
foreach ($t in @('PREAPPROVAL','ADVANCE','LOAN','REIMBURSEMENT')) {
    $page=(Invoke-Api GET "/documents?type=$t&pageNum=1&pageSize=100" $null).data
    $existingByType[$t]=@($page.records)
    foreach ($doc in $existingByType[$t]) {
        if ([string]$doc.summary -like 'QA*' -and $doc.status -ne 'DRAFT') {
            $ok = [string]$doc.status -in @('EFFECTIVE','APPROVED','CHANGED')
            $Results.Add([pscustomobject]@{type=$t;formId=[string]$doc.formId;documentNo=[string]$doc.documentNo;documentId=[string]$doc.id;status=[string]$doc.status;result=$(if($ok){'PASS'}else{'FAIL'});message='Existing QA workflow record discovered from the system'})
        }
    }
}
$targets = [System.Collections.Generic.List[object]]::new()
foreach ($n in $nodes) { $count=1; if ($n.id -in @('rent-preapproval','engineering-preapproval')) { $count=10 }; if ($n.id -eq 'personal-loan') { $count=3 }; for ($i=1;$i -le $count;$i++) { if ($n.id -eq 'rent-preapproval' -and $i -eq 1) { continue }; $targets.Add([pscustomobject]@{node=$n;index=$i}) } }
foreach ($target in $targets) {
    $n=$target.node; $i=[int]$target.index; $type=[string]$n.family
    if ($env:QA_ONLY -and $n.id -ne $env:QA_ONLY) { continue }
    $already = @($existingByType[$type] | Where-Object { $_.formId -eq $n.id -and [string]$_.summary -like 'QA*' })
    if ($already.Count -ge $i) {
        $targetDoc = @($already | Where-Object { $_.summary -eq "QA-$($n.id)-$i" } | Select-Object -First 1)
        if ($targetDoc.Count -eq 0) { $targetDoc = @($already | Select-Object -Skip ($i-1) -First 1) }
        if ($targetDoc.Count -gt 0 -and $targetDoc[0].status -ne 'DRAFT') { continue }
    }
    try {
        $preNo=''; if ($n.other.requirePreapproval) { $allowed=@($n.other.preapprovalFormIds); if ($allowed.Count -gt 0) { $prior=@($Results|Where-Object {$_.result -eq 'PASS' -and $_.status -in @('EFFECTIVE','APPROVED','CHANGED') -and $_.formId -in $allowed}|Select-Object -First 1); if ($prior.Count -gt 0) {$preNo=[string]$prior[0].documentNo} } }
        $Results.Add((Add-TestDocument $type $n $i $preNo))
    } catch {
        $msg=$_.Exception.Message; if ($_.ErrorDetails.Message) {$msg=$_.ErrorDetails.Message}
        $dn=''; $di=''; if ($msg -match 'docNo=([^ ]*) id=([^ ]*)') { $dn=$Matches[1]; $di=$Matches[2] }
        $Results.Add([pscustomobject]@{type=$type;formId=$n.id;documentNo=$dn;documentId=$di;status='BLOCKED';result='FAIL';message=$msg})
    }
    $Results | ConvertTo-Json -Depth 12 | Set-Content -LiteralPath $ReportPath -Encoding UTF8
    Write-Output ("{0} {1} {2}" -f $type,$n.id,$Results[$Results.Count-1].result)
}
$Results | ConvertTo-Json -Depth 12 | Set-Content -LiteralPath $ReportPath -Encoding UTF8
Write-Output "REPORT=$ReportPath"
Write-Output ("PASS={0}; FAIL={1}; TOTAL={2}" -f @($Results|Where-Object result -eq 'PASS').Count,@($Results|Where-Object result -eq 'FAIL').Count,$Results.Count)
