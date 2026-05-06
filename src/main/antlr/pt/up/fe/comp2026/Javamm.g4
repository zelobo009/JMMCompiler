grammar Javamm;

@header {
    package pt.up.fe.comp2026;
}

VOID: 'void';
CLASS : 'class' ;
INT : 'int' ;
BOOL: 'boolean';
FLOAT   : 'float' ;
DOUBLE  : 'double' ;
BYTE    : 'byte' ;
SHORT   : 'short' ;
LONG    : 'long' ;
CHAR    : 'char' ;
STATIC : 'static' ;
RETURN : 'return' ;
PACKAGE: 'package';
IMPORT: 'import';
PUBLIC: 'public';
PRIVATE: 'private';
PROTECTED: 'protected';
EXTENDS: 'extends';

BOOLEAN : ('true'|'false') ;
INTEGER : '0' | [1-9][0-9]* ;
FLOAT_LIT : [0-9]+ '.' [0-9]* ('f'|'F')
          | [0-9]+ ('f'|'F') ;
DOUBLE_LIT: [0-9]+ '.' [0-9]* ('d'|'D')? ;
CHAR_LIT  : '\'' (~['\\] | '\\' .) '\'' ;
ID : [a-zA-Z_$]+[a-zA-Z0-9_$]* ;

WS : [ \t\n\r\f]+ -> skip ;

SINGLE_COMMENT: '//' ~[\r\n]*-> skip;
BLOCK_COMMENT : '/*' .*? '*/' -> skip;

program
    : packageDecl importDecl* classNode=classDecl EOF
    ;

importDecl:
    IMPORT importPath += ID ('.' importPath +=ID)* ';'
;

//package is mandatory
packageDecl
    : PACKAGE path += ID ('.' path +=ID)* ';'
    ;

classDecl
    : CLASS name=ID (EXTENDS extending = ID)?
        '{'
            (varDecl | methodDecl)*
        '}'
    ;

varDecl
    : typeNode = type name=ID ('=' expr)? ';'
    ;

param
    : typeNode = type name=ID
;

type
    : name = INT    (isArray='[' ']')?
    | name = BOOL   (isArray='[' ']')?
    | name = FLOAT  (isArray='[' ']')?
    | name = DOUBLE (isArray='[' ']')?
    | name = BYTE   (isArray='[' ']')?
    | name = SHORT  (isArray='[' ']')?
    | name = LONG   (isArray='[' ']')?
    | name = CHAR   (isArray='[' ']')?
    | name = VOID
    | name = ID     (isArray='[' ']')?
    ;

visibility
    : name = PUBLIC
    | name = PRIVATE
    | name = PROTECTED
;

methodDecl locals[boolean isStatic=false]
    : visibility? (STATIC {$isStatic=true;})?
        returntype= type name=ID
        '(' (param (',' param)*)? ')'
        '{' varDecl* stmt* '}'
    ;

stmt
    : '{'(stmt)* '}' #WrapStmt //
    | 'if' '(' condition = expr ')' stmt ('else' stmt)? #IfStmt //
    | 'while' '(' condition = expr ')' stmt #WhileStmt
    | 'for' '(' forAssign? ';' expr? ';' forAssign? ')' stmt? #ForStmt
    | 'do' stmt 'while' '(' expr ')' ';' #DoStmt
    | expr ';' #ExpressionStmt //
    | name=ID '[' expr ']' '=' expr ';' #ArrayAssignStmt
    | name=ID '=' expr ';' #AssignStmt //
    | RETURN expr? ';' #ReturnStmt //
    ;

expr
    : expr '.' name=ID #FieldAccExpr //
    | expr '.' name=ID '(' (expr (',' expr)*)? ')' #MethodExpr //
    | name=ID '(' (expr (',' expr)*)? ')' #ImplicitThisExpr //
    | expr '[' expr ']' #ArrayExpr //
    | expr '.length' #LengthExpr //
    | op='-' expr #UnaryExpr
    | op='--' expr #UnaryExpr
    | op='+' expr #UnaryExpr
    | op='++' expr #UnaryExpr
    | '!' expr #NegationExpr
    | expr op= '*' expr #BinaryExpr //
    | expr op= '/' expr #BinaryExpr //
    | expr op= '%' expr #BinaryExpr //
    | expr op= '+' expr #BinaryExpr //
    | expr op= '-' expr #BinaryExpr //
    | expr op= '<' expr #BinaryExpr //
    | expr op= '>' expr #BinaryExpr //
    | expr op= '>=' expr #BinaryExpr //
    | expr op= '<=' expr #BinaryExpr //
    | expr op= '==' expr #BinaryExpr //
    | expr op= '!=' expr #BinaryExpr //
    | expr op= '&&' expr #BinaryExpr //
    | expr op= '||' expr #BinaryExpr //
    | 'new' typeNode = type '[' expr ']' #NewArrayExpr //
    | 'new' typeNode = type '['']' '{' ( expr ( ',' expr)*)? '}' #NewArrayInitExpr
    | 'new' object = ID '(' (expr (',' expr)*)? ')' #NewObjectExpr //
    | '(' expr ')' #WrapExpr
    | value=INTEGER #IntegerLiteral //
    | value=FLOAT_LIT #FloatLiteral
    | value=DOUBLE_LIT #DoubleLiteral
    | value=BOOLEAN #BooleanLiteral
    | value=CHAR_LIT #CharLiteral
    | 'this' #ThisExpr //Might become a literal at the top, not sure
    | name=ID #VarRefExpr //
    ;

forAssign
    : name=ID '=' expr #AssignExpr
    ;


